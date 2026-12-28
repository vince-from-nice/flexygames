"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
Object.defineProperty(exports, "__esModule", { value: true });
exports.GroovyJavaDebugAdapter = void 0;
const net = __importStar(require("net"));
const path = __importStar(require("path"));
const vscode = __importStar(require("vscode"));
const groovy_debug_logic_1 = require("./groovy_debug_logic");
const groovy_debug_eval_logic_1 = require("./groovy_debug_eval_logic");
const groovy_breakpoint_bind_1 = require("./groovy_breakpoint_bind");
class GroovyJavaDebugAdapter {
    constructor(port, host = '127.0.0.1', authToken) {
        this.output = new vscode.EventEmitter();
        this.buffer = Buffer.alloc(0);
        this.outgoingSeq = 1000000;
        this.adapterSeqBase = 1000000;
        this.pending = new Map();
        this.queue = [];
        this.connected = false;
        this.javaEvalBlocked = false;
        this.variablesRequestRef = new Map();
        this.javaMessageChain = Promise.resolve();
        this.paramsFallbackUnavailable = false;
        this.stubToGroovy = new Map();
        this.groovyStubPaths = new Map();
        this.authToken = authToken;
        this.onDidSendMessage = this.output.event;
        this.socket = net.connect({ port, host });
        this.socket.on('connect', () => {
            this.connected = true;
            if (this.authToken) {
                this.socket.write(`JavaDebug-Auth: ${this.authToken}\r\n\r\n`);
            }
            for (const message of this.queue) {
                this.write(message);
            }
            this.queue = [];
        });
        this.socket.on('data', (chunk) => this.onData(chunk));
        this.socket.on('error', () => {
            this.terminateAdapter('Java debug adapter socket error');
        });
        this.socket.on('close', () => {
            this.terminateAdapter('Java debug adapter disconnected');
        });
    }
    handleMessage(message) {
        const dap = message;
        if (dap.type === 'request' && (dap.command === 'attach' || dap.command === 'launch') && dap.arguments) {
            dap.arguments.type = 'java';
            dap.arguments.stopOnEntry = false;
        }
        if (dap.type === 'request' && dap.command === 'evaluate') {
            void this.answerEvaluate(dap);
            return;
        }
        if (dap.type === 'request' && dap.command === 'setBreakpoints') {
            void this.answerSetBreakpoints(dap);
            return;
        }
        if (dap.type === 'request' && dap.command === 'scopes' && typeof dap.arguments?.frameId === 'number') {
            this.frameId = dap.arguments.frameId;
            this.cachedRoots = undefined;
        }
        if (dap.type === 'request' && dap.command === 'variables' && typeof dap.seq === 'number') {
            this.variablesRequestRef.set(dap.seq, {
                variablesReference: dap.arguments?.variablesReference,
                frameId: this.frameId
            });
        }
        this.sendToJava(dap);
    }
    dispose() {
        this.rejectAll(new Error('Debug adapter disposed'));
        this.socket.destroy();
        this.output.dispose();
    }
    async answerSetBreakpoints(dap) {
        const requestedPath = dap.arguments?.source?.path;
        const sourcePath = (0, groovy_debug_logic_1.remapGradleBuildOutputToSource)(requestedPath) || requestedPath;
        if (sourcePath && dap.arguments?.source) {
            dap.arguments.source.path = sourcePath;
            dap.arguments.source.name = path.basename(sourcePath);
        }
        const breakpoints = Array.isArray(dap.arguments?.breakpoints) ? dap.arguments.breakpoints : [];
        if (!(0, groovy_breakpoint_bind_1.isGroovySourcePath)(sourcePath)) {
            this.sendToJava(dap);
            return;
        }
        let binding;
        try {
            binding = (0, groovy_breakpoint_bind_1.bindGroovyBreakpoints)(sourcePath, breakpoints);
        }
        catch {
            binding = undefined;
        }
        const groovyPath = path.resolve(binding?.groovyPath || sourcePath);
        const previousStubs = this.groovyStubPaths.get(groovyPath) || [];
        if (!binding) {
            await this.clearStubBreakpoints(previousStubs, dap.arguments);
            this.groovyStubPaths.delete(groovyPath);
            this.sendToJava(dap);
            return;
        }
        for (const [stubPath, mappedGroovy] of binding.stubToGroovy) {
            this.stubToGroovy.set(stubPath, mappedGroovy);
        }
        const currentStubs = binding.groups.map((group) => group.stubPath);
        await this.clearStubBreakpoints(previousStubs.filter((stubPath) => !currentStubs.includes(stubPath)), dap.arguments);
        this.groovyStubPaths.set(groovyPath, currentStubs);
        if (!breakpoints.length) {
            this.respond(dap, true, { breakpoints: [] });
            return;
        }
        const responsesByStub = new Map();
        for (const group of binding.groups) {
            const unique = [];
            const seen = new Set();
            for (const breakpoint of group.breakpoints) {
                const key = `${breakpoint.line}:${breakpoint.column ?? ''}`;
                if (seen.has(key)) {
                    continue;
                }
                seen.add(key);
                unique.push(breakpoint);
            }
            const response = await this.javaRequest('setBreakpoints', {
                ...dap.arguments,
                source: {
                    ...(dap.arguments.source || {}),
                    path: group.stubPath,
                    name: path.basename(group.stubPath)
                },
                breakpoints: unique
            }, 15000);
            responsesByStub.set(group.stubPath, response);
        }
        const merged = binding.resolved.map((item) => {
            if (!item.stubPath) {
                return {
                    verified: false,
                    line: item.line,
                    message: 'No compiled Groovy bytecode for this line'
                };
            }
            const response = responsesByStub.get(item.stubPath);
            const javaBreakpoints = response?.body?.breakpoints || [];
            const match = javaBreakpoints.find((breakpoint) => breakpoint.line === item.line) || javaBreakpoints[0];
            if (!match) {
                return {
                    verified: false,
                    line: item.line,
                    message: response?.message || 'Java debugger did not bind this Groovy breakpoint'
                };
            }
            return {
                ...match,
                line: item.line,
                source: {
                    ...(match.source || dap.arguments.source || {}),
                    path: binding.groovyPath,
                    name: path.basename(binding.groovyPath)
                }
            };
        });
        this.respond(dap, true, { breakpoints: merged });
    }
    async clearStubBreakpoints(stubPaths, originalArgs) {
        for (const stubPath of stubPaths) {
            await this.javaRequest('setBreakpoints', {
                ...(originalArgs || {}),
                source: {
                    ...((originalArgs && originalArgs.source) || {}),
                    path: stubPath,
                    name: path.basename(stubPath)
                },
                breakpoints: []
            }, 15000);
        }
    }
    async answerEvaluate(dap) {
        const expression = typeof dap.arguments?.expression === 'string' ? dap.arguments.expression : '';
        const frameId = typeof dap.arguments?.frameId === 'number' ? dap.arguments.frameId : this.frameId;
        if (frameId !== undefined) {
            this.frameId = frameId;
        }
        this.javaEvalBlocked = false;
        const evalContext = dap.arguments?.context;
        const isAssignmentLike = /[^!<>=]=[^=]/.test(expression) || expression.includes('++') || expression.includes('--');
        if (isAssignmentLike || evalContext === 'repl') {
            dap.arguments.expression = (0, groovy_debug_eval_logic_1.rewriteGroovyEvaluate)(expression);
            this.sendToJava(dap);
            return;
        }
        const parts = (0, groovy_debug_eval_logic_1.splitPropertyPath)(expression);
        if ((0, groovy_debug_eval_logic_1.isPurePropertyPath)(expression) && parts.length && frameId !== undefined) {
            try {
                const roots = await this.loadFrameRoots(frameId);
                const node = await (0, groovy_debug_eval_logic_1.resolveVariablePath)(parts, roots, ref => this.loadVars(ref));
                if (node) {
                    this.respond(dap, true, {
                        result: node.value,
                        type: node.type,
                        variablesReference: node.variablesReference || 0
                    });
                    return;
                }
            }
            catch {
                // fall through to Java evaluate
            }
        }
        const candidates = (0, groovy_debug_eval_logic_1.javaEvaluateExpressions)(expression);
        for (const candidate of candidates) {
            const result = await this.evaluate(candidate, 1500);
            if (this.javaEvalBlocked) {
                break;
            }
            if (!(0, groovy_debug_eval_logic_1.isUsefulEvalResult)(result)) {
                continue;
            }
            this.respond(dap, true, {
                result: result.result,
                type: result.type,
                variablesReference: result.variablesReference || 0
            });
            return;
        }
        if (expression) {
            dap.arguments.expression = (0, groovy_debug_eval_logic_1.rewriteGroovyEvaluate)(expression);
        }
        this.sendToJava(dap);
    }
    sendToJava(message) {
        if (!this.connected) {
            this.queue.push(message);
            return;
        }
        this.write(message);
    }
    write(message) {
        const json = JSON.stringify(message);
        this.socket.write(`Content-Length: ${Buffer.byteLength(json, 'utf8')}\r\n\r\n${json}`);
    }
    onData(chunk) {
        this.buffer = Buffer.concat([this.buffer, chunk]);
        for (const message of this.takeMessages()) {
            if (this.consumeAdapterResponse(message)) {
                continue;
            }
            this.javaMessageChain = this.javaMessageChain.then(() => this.onJavaMessage(message)).catch(() => undefined);
        }
    }
    consumeAdapterResponse(message) {
        if (message.type !== 'response' || typeof message.request_seq !== 'number') {
            return false;
        }
        if (this.pending.has(message.request_seq)) {
            const pending = this.pending.get(message.request_seq);
            this.pending.delete(message.request_seq);
            pending?.resolve(message);
            return true;
        }
        return message.request_seq >= this.adapterSeqBase;
    }
    takeMessages() {
        const messages = [];
        while (true) {
            const headerEnd = this.buffer.indexOf('\r\n\r\n');
            if (headerEnd < 0) {
                break;
            }
            const header = this.buffer.slice(0, headerEnd).toString('utf8');
            const match = /Content-Length:\s*(\d+)/i.exec(header);
            if (!match) {
                this.buffer = this.buffer.slice(headerEnd + 4);
                continue;
            }
            const length = Number(match[1]);
            const bodyStart = headerEnd + 4;
            if (this.buffer.length < bodyStart + length) {
                break;
            }
            const body = this.buffer.slice(bodyStart, bodyStart + length).toString('utf8');
            this.buffer = this.buffer.slice(bodyStart + length);
            try {
                messages.push(JSON.parse(body));
            }
            catch {
                // skip malformed DAP body
            }
        }
        return messages;
    }
    async onJavaMessage(message) {
        if (message.type === 'response' && typeof message.request_seq === 'number' && this.pending.has(message.request_seq)) {
            const pending = this.pending.get(message.request_seq);
            this.pending.delete(message.request_seq);
            pending?.resolve(message);
            return;
        }
        if (message.type === 'response' && message.command === 'scopes') {
            const local = (message.body?.scopes || []).find((scope) => /local/i.test(scope.name || ''));
            this.localScopeRef = local?.variablesReference ?? message.body?.scopes?.[0]?.variablesReference;
        }
        if (message.type === 'response' && message.command === 'variables' && typeof message.request_seq === 'number') {
            const pending = this.variablesRequestRef.get(message.request_seq);
            this.variablesRequestRef.delete(message.request_seq);
            if (pending !== undefined
                && pending.variablesReference === this.localScopeRef
                && pending.frameId === this.frameId
                && Array.isArray(message.body?.variables)) {
                message.body.variables = await this.withGrailsImplicits(message.body.variables, pending.frameId);
            }
            if (Array.isArray(message.body?.variables)) {
                message.body.variables = await this.unwrapLazyVariables(message.body.variables);
            }
        }
        this.rewriteDebugSources(message);
        this.output.fire(message);
    }
    rewriteDebugSources(message) {
        if (message.type === 'response' && message.command === 'stackTrace' && Array.isArray(message.body?.stackFrames)) {
            for (const frame of message.body.stackFrames) {
                this.rewriteFrameSource(frame);
            }
        }
        if (message.body?.source?.path) {
            this.rewriteFrameSource({ source: message.body.source });
        }
    }
    rewriteFrameSource(frame) {
        const src = frame.source;
        if (!src?.path) {
            return;
        }
        const fromStub = (0, groovy_breakpoint_bind_1.remapBoundSourcePath)(src.path, this.stubToGroovy);
        const mapped = (0, groovy_debug_logic_1.remapGradleBuildOutputToSource)(fromStub);
        if (mapped === src.path) {
            return;
        }
        src.path = mapped;
        src.name = path.basename(mapped);
    }
    async withGrailsImplicits(variables, frameId) {
        const roots = asNodes(variables);
        this.cachedRoots = roots;
        this.cachedRootsFrame = frameId;
        try {
            const extras = await (0, groovy_debug_eval_logic_1.collectGrailsImplicitsFromTree)(roots, ref => this.loadVars(ref));
            let injected = extras.filter(extra => !roots.some(root => root.name === extra.name));
            if (!injected.some(item => item.name === 'params')
                && frameId !== undefined
                && isGrailsControllerFrame(roots)
                && !this.paramsFallbackUnavailable) {
                const fromEval = await this.evaluateParamsFallback();
                if (fromEval) {
                    injected = [fromEval, ...injected];
                }
                else {
                    this.paramsFallbackUnavailable = true;
                }
            }
            if (!injected.length) {
                return variables;
            }
            return [
                ...injected.map(extra => ({
                    name: extra.name,
                    value: extra.value,
                    type: extra.type,
                    variablesReference: extra.variablesReference,
                    evaluateName: extra.evaluateName,
                    presentationHint: { kind: 'virtual' }
                })),
                ...variables
            ];
        }
        catch {
            return variables;
        }
    }
    async evaluateParamsFallback() {
        for (const expression of (0, groovy_debug_eval_logic_1.javaEvaluateExpressions)('params')) {
            if (this.javaEvalBlocked) {
                break;
            }
            const result = await this.evaluate(expression, 1500);
            if (!(0, groovy_debug_eval_logic_1.isUsefulEvalResult)(result)) {
                continue;
            }
            return {
                name: 'params',
                value: result.result,
                type: result.type,
                variablesReference: result.variablesReference || 0,
                evaluateName: expression
            };
        }
        return undefined;
    }
    async loadFrameRoots(frameId) {
        if (this.cachedRoots && this.cachedRootsFrame === frameId) {
            return this.cachedRoots;
        }
        const scopes = await this.javaRequest('scopes', { frameId });
        const roots = [];
        for (const scope of scopes.body?.scopes || []) {
            if (!scope.variablesReference) {
                continue;
            }
            roots.push(...await this.loadVars(scope.variablesReference));
        }
        this.cachedRoots = roots;
        this.cachedRootsFrame = frameId;
        return roots;
    }
    async loadVars(variablesReference) {
        const response = await this.javaRequest('variables', { variablesReference });
        const variables = await this.unwrapLazyVariables(response.body?.variables || []);
        return asNodes(variables);
    }
    async unwrapLazyVariables(variables) {
        const unwrapped = [];
        for (const variable of variables) {
            unwrapped.push(await this.unwrapLazyVariable(variable));
        }
        return unwrapped;
    }
    async unwrapLazyVariable(variable) {
        if (!variable?.presentationHint?.lazy || !variable.variablesReference) {
            return variable;
        }
        const response = await this.javaRequest('variables', {
            variablesReference: variable.variablesReference
        }, 5000);
        const children = Array.isArray(response.body?.variables) ? response.body.variables : [];
        if (response.success === false || children.length !== 1) {
            return variable;
        }
        const resolved = children[0] || {};
        const presentationHint = {
            ...(variable.presentationHint || {}),
            ...(resolved.presentationHint || {})
        };
        delete presentationHint.lazy;
        return {
            ...variable,
            value: resolved.value ?? variable.value,
            type: resolved.type || variable.type,
            variablesReference: resolved.variablesReference || 0,
            namedVariables: resolved.namedVariables ?? variable.namedVariables,
            indexedVariables: resolved.indexedVariables ?? variable.indexedVariables,
            evaluateName: resolved.evaluateName || variable.evaluateName,
            presentationHint: Object.keys(presentationHint).length ? presentationHint : undefined
        };
    }
    evaluate(expression, timeoutMs = 1500) {
        if (!this.frameId) {
            return Promise.resolve(undefined);
        }
        return this.javaRequest('evaluate', {
            expression,
            frameId: this.frameId,
            context: 'watch'
        }, timeoutMs).then(message => {
            if ((0, groovy_debug_eval_logic_1.isMissingJavaProjectError)(message.message)) {
                this.javaEvalBlocked = true;
            }
            if (message.success === false || !(0, groovy_debug_eval_logic_1.isUsefulEvalResult)(message.body)) {
                return undefined;
            }
            return message.body;
        });
    }
    javaRequest(command, args, timeoutMs = 2000) {
        const seq = this.outgoingSeq++;
        const request = { seq, type: 'request', command, arguments: args };
        return new Promise(resolve => {
            const timer = setTimeout(() => {
                this.pending.delete(seq);
                resolve({ success: false });
            }, timeoutMs);
            this.pending.set(seq, {
                resolve: message => {
                    clearTimeout(timer);
                    resolve(message);
                },
                reject: () => {
                    clearTimeout(timer);
                    resolve({ success: false });
                }
            });
            this.sendToJava(request);
        });
    }
    respond(request, success, body) {
        this.output.fire({
            type: 'response',
            request_seq: request.seq,
            success,
            command: request.command,
            body
        });
    }
    rejectAll(error) {
        for (const pending of this.pending.values()) {
            pending.reject(error);
        }
        this.pending.clear();
    }
    terminateAdapter(reason) {
        this.rejectAll(new Error(reason));
        this.output.fire({ type: 'event', event: 'terminated' });
    }
}
exports.GroovyJavaDebugAdapter = GroovyJavaDebugAdapter;
function isGrailsControllerFrame(roots) {
    const self = roots.find(root => root.name === 'this');
    return Boolean(self?.value && /Controller\b/.test(self.value));
}
function asNodes(variables) {
    return variables.map(variable => ({
        name: String(variable.name || ''),
        value: String(variable.value ?? ''),
        type: variable.type,
        variablesReference: Number(variable.variablesReference) || 0
    }));
}
//# sourceMappingURL=groovy_debug_adapter.js.map