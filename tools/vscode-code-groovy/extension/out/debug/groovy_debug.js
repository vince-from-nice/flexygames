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
exports.registerGroovyDebug = registerGroovyDebug;
const gradle_debug_terminal_1 = require("./gradle_debug_terminal");
const http = __importStar(require("http"));
const https = __importStar(require("https"));
const net = __importStar(require("net"));
const path = __importStar(require("path"));
const vscode = __importStar(require("vscode"));
const groovy_debug_adapter_1 = require("./groovy_debug_adapter");
const groovy_debug_inspect_1 = require("./groovy_debug_inspect");
const groovy_debug_logic_1 = require("./groovy_debug_logic");
function registerGroovyDebug(context) {
    try {
        const initScriptDir = path.join(context.globalStorageUri.fsPath, 'gradle-jdwp-init');
        const controller = new GroovyDebugController(initScriptDir);
        context.subscriptions.push(controller, vscode.debug.registerDebugConfigurationProvider('groovy', controller), vscode.debug.registerDebugConfigurationProvider('groovy', new GroovyDynamicConfigProvider(), vscode.DebugConfigurationProviderTriggerKind.Dynamic), vscode.debug.registerDebugAdapterDescriptorFactory('groovy', new GroovyDebugAdapterFactory()), vscode.debug.registerDebugAdapterTrackerFactory('groovy', new GroovyDebugTrackerFactory()), vscode.commands.registerCommand('cgroovy.debugApp', () => controller.startFromCommand()));
        (0, groovy_debug_inspect_1.registerGroovyDebugInspection)(context);
    }
    catch (error) {
        console.error('Code Groovy debug registration failed', error);
        void vscode.window.showErrorMessage(`Code Groovy debug failed to register: ${error instanceof Error ? error.message : String(error)}`);
    }
}
class GroovyDebugTrackerFactory {
    createDebugAdapterTracker(session) {
        return {
            onDidSendMessage: message => {
                const event = message;
                if (event.type === 'event' && event.event === 'continued') {
                    GroovyDebugController.notifyDebugContinued(session.name);
                }
            }
        };
    }
}
class GroovyDebugController {
    constructor(initScriptDir) {
        this.initScriptDir = initScriptDir;
        this.appReadyHandled = false;
        this.appReadyOptions = { openBrowser: true };
        this.output = vscode.window.createOutputChannel('Code Groovy Debug');
        this.status = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Left, 50);
        this.disposables = [
            this.output,
            this.status,
            vscode.debug.onDidTerminateDebugSession(session => {
                if (this.launchedSessionName && session.name === this.launchedSessionName) {
                    this.launchedSessionName = undefined;
                    this.stopLaunchedProcess();
                    this.hideDebugStatus();
                }
            })
        ];
    }
    static prepareContinueBeforeBrowser(sessionName, enabled) {
        GroovyDebugController.continueBeforeBrowser.delete(sessionName);
        if (!enabled) {
            return;
        }
        let resolve;
        const promise = new Promise(done => {
            resolve = done;
        });
        GroovyDebugController.continueBeforeBrowser.set(sessionName, { promise, resolve });
    }
    static notifyDebugContinued(sessionName) {
        const gate = GroovyDebugController.continueBeforeBrowser.get(sessionName);
        if (!gate) {
            return;
        }
        gate.resolve();
        GroovyDebugController.continueBeforeBrowser.delete(sessionName);
    }
    dispose() {
        this.stopLaunchedProcess();
        this.hideDebugStatus();
        for (const disposable of this.disposables) {
            disposable.dispose();
        }
    }
    async resolveDebugConfiguration(folder, config, token) {
        if (config.type && config.type !== 'groovy') {
            return config;
        }
        if (!(await ensureJavaDebugger())) {
            return undefined;
        }
        const project = this.detectProject(folder);
        const input = config;
        if (!input.request) {
            input.request = (0, groovy_debug_logic_1.defaultRequest)(project.kind, Boolean(project.gradlew));
        }
        if (!input.name) {
            input.name = input.request === 'launch' ? (0, groovy_debug_logic_1.defaultLaunchName)(project.kind) : 'Groovy: Attach';
        }
        if (input.request === 'launch') {
            const debugPort = (0, groovy_debug_logic_1.parseDebugPort)(input.port);
            if (await isDebugPortOpen(debugPort)) {
                const choice = await vscode.window.showWarningMessage(`Port ${debugPort} is already in use (often a previous bootRun).`, 'Attach to existing JVM', 'Cancel');
                if (choice === 'Attach to existing JVM') {
                    input.request = 'attach';
                    if (!input.name || input.name.startsWith('Groovy: Launch')) {
                        input.name = 'Groovy: Attach';
                    }
                }
                else {
                    return undefined;
                }
            }
            else {
                const started = await this.launchGradle(project, input, token);
                if (!started) {
                    return undefined;
                }
            }
        }
        input.projectName = (0, groovy_debug_logic_1.pickJavaProjectName)({
            configured: input.projectName,
            launchModule: input.module || project.launchModule,
            projectRoot: project.projectRoot,
            jdtNames: await listJdtProjectNames()
        });
        const javaConfig = (0, groovy_debug_logic_1.toJavaAttachConfig)(input, project.sourcePaths, input.request === 'launch' ? (0, groovy_debug_logic_1.defaultLaunchName)(project.kind) : 'Groovy: Attach');
        if (input.request === 'launch') {
            this.launchedSessionName = javaConfig.name;
            const jdwpSuspend = input.jdwpSuspend === 'y' ? 'y' : 'n';
            GroovyDebugController.prepareContinueBeforeBrowser(javaConfig.name, jdwpSuspend === 'y');
        }
        return {
            ...javaConfig,
            type: 'groovy'
        };
    }
    async startFromCommand() {
        const editorFolder = vscode.window.activeTextEditor
            ? vscode.workspace.getWorkspaceFolder(vscode.window.activeTextEditor.document.uri)
            : undefined;
        const folder = editorFolder ?? vscode.workspace.workspaceFolders?.[0];
        const project = this.detectProject(folder);
        const request = (0, groovy_debug_logic_1.defaultRequest)(project.kind, Boolean(project.gradlew));
        await vscode.debug.startDebugging(folder, {
            type: 'groovy',
            request,
            name: request === 'launch' ? (0, groovy_debug_logic_1.defaultLaunchName)(project.kind) : 'Groovy: Attach'
        });
    }
    detectProject(folder) {
        const workspaceRoot = folder?.uri.fsPath || vscode.workspace.workspaceFolders?.[0]?.uri.fsPath;
        if (!workspaceRoot) {
            return {
                kind: 'unknown',
                projectRoot: '',
                sourcePaths: []
            };
        }
        const configuredModules = vscode.workspace.getConfiguration('codeGroovy').get('modules', ['domain', 'web', 'api']);
        return (0, groovy_debug_logic_1.detectDebugProject)(workspaceRoot, configuredModules);
    }
    async launchGradle(project, input, token) {
        const debugConfig = vscode.workspace.getConfiguration('codeGroovy');
        const jdwpWaitMs = debugConfig.get('debug.attachTimeoutMs', 600000);
        const debugPort = (0, groovy_debug_logic_1.parseDebugPort)(input.port);
        input.useBootRunDebugJvm = debugConfig.get('debug.useBootRunDebugJvm', false);
        input.gradleConsole = debugConfig.get('debug.gradleConsole', 'rich');
        input.jdwpSuspend = input.jdwpSuspend ?? debugConfig.get('debug.jdwpSuspend', 'n');
        this.appReadyHandled = false;
        this.appReadyOptions = {
            openBrowser: input.openBrowserOnReady ?? debugConfig.get('debug.openBrowserOnReady', true),
            serverUrl: (input.serverUrl || debugConfig.get('debug.serverUrl', '')).trim() || undefined,
            sessionName: input.name
        };
        let command;
        try {
            command = (0, groovy_debug_logic_1.buildGradleDebugCommand)(project, input, this.initScriptDir);
        }
        catch (error) {
            void vscode.window.showErrorMessage(error instanceof Error ? error.message : String(error));
            return false;
        }
        if (!command) {
            void vscode.window.showErrorMessage('No Gradle wrapper found. Start the app with JDWP and use Groovy: Attach, or open a Gradle project.');
            return false;
        }
        this.stopLaunchedProcess();
        this.hideDebugStatus();
        this.output.clear();
        this.output.appendLine(`${command.command} ${command.args.join(' ')}`);
        this.output.appendLine(`cwd: ${command.cwd}`);
        this.setDebugStatus({ phase: 'starting', message: 'Starting Gradle…' });
        return vscode.window.withProgress({
            location: vscode.ProgressLocation.Notification,
            title: 'Groovy debug',
            cancellable: true
        }, async (progress, progressToken) => {
            const { token: combined, dispose: disposeMerged } = token
                ? mergeCancellation(token, progressToken)
                : { token: progressToken, dispose: () => undefined };
            try {
                return await this.spawnAndWaitForJdwp(command.command, command.args, command.cwd, jdwpWaitMs, debugPort, combined, progress, this.appReadyOptions.serverUrl);
            }
            finally {
                disposeMerged();
            }
        });
    }
    spawnAndWaitForJdwp(command, args, cwd, jdwpWaitMs, debugPort, token, progress, configuredServerUrl) {
        return new Promise(resolve => {
            let settled = false;
            let buffer = '';
            let pollTimer;
            let appTaskStarted = false;
            let lastProgress = '';
            let notifiedBuild = false;
            let notifiedRunning = false;
            const launchTimeoutMs = (0, groovy_debug_logic_1.gradleStartupTimeoutMs)(jdwpWaitMs);
            const clearTimers = () => {
                clearTimeout(launchTimer);
                if (pollTimer) {
                    clearInterval(pollTimer);
                }
            };
            const trimBuffer = () => {
                const max = 200000;
                if (buffer.length > max) {
                    buffer = buffer.slice(-max);
                }
            };
            const finish = (ok, message) => {
                if (settled) {
                    return;
                }
                settled = true;
                cancelListener.dispose();
                trimBuffer();
                clearTimers();
                if (!ok) {
                    this.launchedSessionName = undefined;
                    this.stopLaunchedProcess();
                    this.hideDebugStatus();
                    if (message) {
                        void vscode.window.showErrorMessage(message);
                    }
                }
                else {
                    this.debugTerminal?.show(false);
                }
                resolve(ok);
            };
            const cancelListener = token.onCancellationRequested(() => {
                finish(false, 'Groovy debug start cancelled.');
            });
            if (token.isCancellationRequested) {
                finish(false, 'Groovy debug start cancelled.');
                return;
            }
            const launchTimer = setTimeout(() => {
                finish(false, `Timed out waiting for JDWP on port ${debugPort} after ${Math.round(launchTimeoutMs / 1000)}s. Check the Code Groovy Debug output (bootRun can run a long time before the JVM opens the port). Increase codeGroovy.debug.attachTimeoutMs if needed.`);
            }, launchTimeoutMs);
            const startPortPoll = () => {
                if (pollTimer) {
                    return;
                }
                pollTimer = setInterval(() => {
                    if (settled) {
                        return;
                    }
                    void isDebugPortOpen(debugPort).then(open => {
                        if (open) {
                            finish(true);
                        }
                    });
                }, 400);
            };
            const noteAppTaskStarted = () => {
                if (appTaskStarted || settled) {
                    return;
                }
                appTaskStarted = true;
                progress.report({ message: 'bootRun started — waiting for JVM debug port…' });
                startPortPoll();
            };
            const tryFinishOnJdwp = () => {
                if ((0, groovy_debug_logic_1.isJdwpListening)(buffer)) {
                    finish(true);
                }
            };
            const onChunk = (text) => {
                if (!settled) {
                    buffer += text;
                    trimBuffer();
                }
                if ((0, groovy_debug_logic_1.hasGradleAppTaskStarted)(buffer)) {
                    noteAppTaskStarted();
                }
                const status = (0, groovy_debug_logic_1.readGradleDebugStatus)(buffer);
                this.setDebugStatus(status);
                if (!settled && status.message !== lastProgress) {
                    lastProgress = status.message;
                    progress.report({ message: status.message });
                }
                if (!notifiedBuild && status.phase === 'jdwp') {
                    notifiedBuild = true;
                    void vscode.window.showInformationMessage('Debug JVM is listening.');
                }
                if (!notifiedRunning && status.phase === 'running') {
                    notifiedRunning = true;
                    void this.scheduleApplicationReady(buffer, configuredServerUrl, progress);
                }
                tryFinishOnJdwp();
            };
            const pty = new gradle_debug_terminal_1.GradleRunPseudoterminal(command, args, cwd, onChunk, code => {
                if (settled) {
                    return;
                }
                void this.handleGradleProcessExit(code, debugPort, buffer, finish);
            });
            this.gradlePty = pty;
            this.debugTerminal?.dispose();
            this.debugTerminal = vscode.window.createTerminal({
                name: 'Groovy Debug',
                pty,
                iconPath: new vscode.ThemeIcon('debug-alt')
            });
            this.debugTerminal.show(true);
        });
    }
    scheduleApplicationReady(buffer, configuredServerUrl, progress) {
        if (this.appReadyHandled || this.appReadyInFlight) {
            return;
        }
        this.appReadyInFlight = this.handleApplicationReady(buffer, configuredServerUrl, progress).finally(() => {
            this.appReadyInFlight = undefined;
        });
    }
    async handleApplicationReady(buffer, configuredServerUrl, progress) {
        if (this.appReadyHandled) {
            return;
        }
        const url = (0, groovy_debug_logic_1.resolveAppServerUrl)(buffer, configuredServerUrl);
        if (!url) {
            void vscode.window.showInformationMessage('Application startup line detected. Set codeGroovy.debug.serverUrl or serverUrl in launch.json to probe HTTP and open the browser.');
            return;
        }
        progress.report({ message: `Waiting for ${url} to respond…` });
        this.setDebugStatus({ phase: 'running', message: `Waiting for ${url}…` });
        const sessionName = this.appReadyOptions.sessionName ?? this.launchedSessionName;
        const continueGate = sessionName ? GroovyDebugController.continueBeforeBrowser.get(sessionName) : undefined;
        if (continueGate) {
            progress.report({ message: 'Press Continue (F5) in the debugger so the app can finish starting…' });
            await Promise.race([
                continueGate.promise,
                sleep(600000)
            ]);
        }
        const ready = await waitForHttpReady(url, 300000);
        if (!ready) {
            void vscode.window.showWarningMessage(`App log says it started but ${url} did not respond within 5 minutes.`);
            return;
        }
        this.appReadyHandled = true;
        this.setDebugStatus({ phase: 'running', message: `Ready · ${url}` });
        const openLabel = 'Open in browser';
        if (this.appReadyOptions.openBrowser) {
            await vscode.env.openExternal(vscode.Uri.parse(url));
        }
        void vscode.window.showInformationMessage(`Application ready at ${url}`, openLabel).then(choice => {
            if (choice === openLabel) {
                void vscode.env.openExternal(vscode.Uri.parse(url));
            }
        });
    }
    async handleGradleProcessExit(code, debugPort, buffer, finish) {
        for (let attempt = 0; attempt < 20; attempt++) {
            if (await isDebugPortOpen(debugPort)) {
                finish(true);
                return;
            }
            await sleep(250);
        }
        const summary = (0, groovy_debug_logic_1.summarizeGradleFailure)(buffer);
        finish(false, summary
            ?? `Gradle exited before the app opened a debug port (code ${code}). Check the Code Groovy Debug output. Port ${debugPort} may already be in use.`);
    }
    setDebugStatus(status) {
        const icons = {
            starting: '$(sync~spin)',
            compiling: '$(sync~spin)',
            compiled: '$(check)',
            jdwp: '$(debug-alt)',
            running: '$(play)',
            failed: '$(error)'
        };
        this.status.text = `${icons[status.phase]} Groovy: ${status.message}`;
        this.status.tooltip = 'Code Groovy debug';
        this.status.show();
    }
    hideDebugStatus() {
        this.status.hide();
    }
    stopLaunchedProcess() {
        this.gradlePty?.killChild();
        this.gradlePty = undefined;
    }
}
GroovyDebugController.continueBeforeBrowser = new Map();
class GroovyDynamicConfigProvider {
    provideDebugConfigurations(folder, _token) {
        const existing = vscode.workspace.getConfiguration('launch', folder).get('configurations');
        return (0, groovy_debug_logic_1.dynamicDebugConfigurations)((0, groovy_debug_logic_1.buildInitialDebugConfigurations)(), existing);
    }
}
async function ensureJavaDebugger() {
    const javaDebug = vscode.extensions.getExtension(groovy_debug_logic_1.JAVA_DEBUG_EXTENSION_ID);
    if (!javaDebug) {
        const choice = await vscode.window.showErrorMessage('Debugging Groovy/Grails requires the Debugger for Java extension.', 'Install');
        if (choice === 'Install') {
            await vscode.commands.executeCommand('workbench.extensions.installExtension', groovy_debug_logic_1.JAVA_DEBUG_EXTENSION_ID);
            void vscode.window.showInformationMessage('Install Debugger for Java, then start debug again.');
        }
        return false;
    }
    return true;
}
class GroovyDebugAdapterFactory {
    async createDebugAdapterDescriptor(_session, _executable) {
        if (!(await ensureJavaDebugger())) {
            throw new Error('Debugger for Java is not installed.');
        }
        const session = await vscode.window.withProgress({
            location: vscode.ProgressLocation.Notification,
            title: 'Starting Java debug adapter…'
        }, () => waitForJavaDebugPort());
        return new vscode.DebugAdapterInlineImplementation(new groovy_debug_adapter_1.GroovyJavaDebugAdapter(session.port, session.host, session.authToken));
    }
}
function parseDebugSessionDescriptor(session) {
    if (typeof session === 'number' && session > 0) {
        return { port: session, host: '127.0.0.1' };
    }
    if (session && typeof session === 'object') {
        const port = Number(session.port);
        if (Number.isInteger(port) && port > 0) {
            const host = typeof session.host === 'string' && session.host.trim() ? session.host.trim() : '127.0.0.1';
            const authToken = typeof session.authToken === 'string' && session.authToken ? session.authToken : undefined;
            return { port, host, authToken };
        }
    }
    return undefined;
}
async function waitForJavaDebugPort() {
    const redhat = vscode.extensions.getExtension('redhat.java');
    const javaDebug = vscode.extensions.getExtension(groovy_debug_logic_1.JAVA_DEBUG_EXTENSION_ID);
    if (redhat) {
        const api = await redhat.activate();
        if (api && typeof api.serverReady === 'function') {
            await api.serverReady();
        }
    }
    if (javaDebug && !javaDebug.isActive) {
        await javaDebug.activate();
    }
    const commandNames = ['vscode.java.startDebugSession', 'java.startDebugSession'];
    let lastError;
    const maxAttempts = 150;
    for (let attempt = 0; attempt < maxAttempts; attempt++) {
        const available = await vscode.commands.getCommands(true);
        for (const name of commandNames) {
            if (!available.includes(name)) {
                continue;
            }
            try {
                const session = await vscode.commands.executeCommand(name, JSON.stringify({ protocolVersion: 2 }));
                const descriptor = parseDebugSessionDescriptor(session);
                if (descriptor) {
                    return descriptor;
                }
                lastError = new Error(`${name} returned ${String(session)}`);
            }
            catch (error) {
                lastError = error instanceof Error ? error : new Error(String(error));
            }
        }
        await sleep(400);
    }
    throw lastError ?? new Error('Java language server did not start a debug port. Wait until Language Support for Java finishes loading, then try again.');
}
function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}
async function waitForHttpReady(url, timeoutMs) {
    const deadline = Date.now() + timeoutMs;
    while (Date.now() < deadline) {
        if (await probeHttpOnce(url)) {
            return true;
        }
        await sleep(750);
    }
    return false;
}
function probeHttpOnce(url) {
    return new Promise(resolve => {
        let parsed;
        try {
            parsed = new URL(url);
        }
        catch {
            resolve(false);
            return;
        }
        const lib = parsed.protocol === 'https:' ? https : http;
        const req = lib.request({
            hostname: parsed.hostname,
            port: parsed.port || (parsed.protocol === 'https:' ? 443 : 80),
            path: `${parsed.pathname || '/'}${parsed.search}`,
            method: 'GET',
            timeout: 4000
        }, res => {
            res.resume();
            resolve(res.statusCode !== undefined && res.statusCode > 0 && res.statusCode < 500);
        });
        req.on('timeout', () => {
            req.destroy();
            resolve(false);
        });
        req.on('error', () => resolve(false));
        req.end();
    });
}
async function listJdtProjectNames() {
    try {
        const uris = await vscode.commands.executeCommand('java.project.getAll');
        if (!Array.isArray(uris)) {
            return [];
        }
        return uris
            .map(uri => {
            try {
                return path.basename(vscode.Uri.parse(uri).fsPath);
            }
            catch {
                return path.basename(String(uri).replace(/\/$/, ''));
            }
        })
            .filter(Boolean);
    }
    catch {
        return [];
    }
}
async function isDebugPortOpen(port) {
    for (const host of ['127.0.0.1', '::1']) {
        if (await isDebugPortOpenOnHost(host, port)) {
            return true;
        }
    }
    return false;
}
function isDebugPortOpenOnHost(host, port) {
    return new Promise(resolve => {
        const socket = net.connect({ host, port }, () => {
            socket.destroy();
            resolve(true);
        });
        socket.setTimeout(800, () => {
            socket.destroy();
            resolve(false);
        });
        socket.on('error', () => {
            socket.destroy();
            resolve(false);
        });
    });
}
function mergeCancellation(first, second) {
    const source = new vscode.CancellationTokenSource();
    const d1 = first.onCancellationRequested(() => source.cancel());
    const d2 = second.onCancellationRequested(() => source.cancel());
    if (first.isCancellationRequested || second.isCancellationRequested) {
        source.cancel();
    }
    return {
        token: source.token,
        dispose: () => {
            d1.dispose();
            d2.dispose();
            source.dispose();
        }
    };
}
//# sourceMappingURL=groovy_debug.js.map