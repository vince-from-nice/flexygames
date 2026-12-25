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
exports.JAVA_DEBUG_EXTENSION_ID = exports.DEFAULT_DEBUG_PORT = void 0;
exports.parseDebugPort = parseDebugPort;
exports.findGradleWrapper = findGradleWrapper;
exports.detectDebugProject = detectDebugProject;
exports.collectDebugSourcePaths = collectDebugSourcePaths;
exports.buildGradleDebugCommand = buildGradleDebugCommand;
exports.bootRunDebugJvmFlags = bootRunDebugJvmFlags;
exports.isBootRunLikeGradleTask = isBootRunLikeGradleTask;
exports.jdwpAgentLib = jdwpAgentLib;
exports.gradleJavaExecJdwpInitScript = gradleJavaExecJdwpInitScript;
exports.summarizeGradleFailure = summarizeGradleFailure;
exports.toJavaAttachConfig = toJavaAttachConfig;
exports.pickJavaProjectName = pickJavaProjectName;
exports.defaultLaunchName = defaultLaunchName;
exports.defaultRequest = defaultRequest;
exports.isJdwpListening = isJdwpListening;
exports.hasGradleAppTaskStarted = hasGradleAppTaskStarted;
exports.gradleStartupTimeoutMs = gradleStartupTimeoutMs;
exports.isAppRunning = isAppRunning;
exports.extractAppReadyUrl = extractAppReadyUrl;
exports.normalizeBrowserUrl = normalizeBrowserUrl;
exports.resolveAppServerUrl = resolveAppServerUrl;
exports.readGradleDebugStatus = readGradleDebugStatus;
exports.lastGradleTask = lastGradleTask;
exports.buildInitialDebugConfigurations = buildInitialDebugConfigurations;
exports.dynamicDebugConfigurations = dynamicDebugConfigurations;
exports.remapGradleBuildOutputToSource = remapGradleBuildOutputToSource;
const fs = __importStar(require("fs"));
const path = __importStar(require("path"));
const grails_module_detector_1 = require("../groovy/grails_module_detector");
exports.DEFAULT_DEBUG_PORT = 5005;
exports.JAVA_DEBUG_EXTENSION_ID = 'vscjava.vscode-java-debug';
const PREFERRED_BOOT_MODULES = ['web', 'api', 'app'];
const ROOT_SOURCE_CANDIDATES = [
    'grails-app',
    path.join('src', 'main', 'groovy'),
    path.join('src', 'main', 'java'),
    path.join('src', 'test', 'groovy'),
    path.join('src', 'test', 'java'),
    path.join('src', 'integration-test', 'groovy'),
    path.join('src', 'integration-test', 'java')
];
function parseDebugPort(value, fallback = exports.DEFAULT_DEBUG_PORT) {
    if (typeof value === 'number' && Number.isInteger(value) && value > 0) {
        return value;
    }
    if (typeof value === 'string' && value.trim()) {
        const parsed = Number(value);
        if (Number.isInteger(parsed) && parsed > 0) {
            return parsed;
        }
    }
    return fallback;
}
function findGradleWrapper(startDir, platform = process.platform) {
    let current = startDir;
    for (let depth = 0; depth < 6; depth++) {
        const win = path.join(current, 'gradlew.bat');
        const unix = path.join(current, 'gradlew');
        if (platform === 'win32' && fs.existsSync(win)) {
            return win;
        }
        if (fs.existsSync(unix)) {
            return unix;
        }
        if (fs.existsSync(win)) {
            return win;
        }
        const parent = path.dirname(current);
        if (parent === current) {
            break;
        }
        current = parent;
    }
    return undefined;
}
function detectDebugProject(workspaceRoot, configuredModules = ['domain', 'web', 'api']) {
    const gradlew = findGradleWrapper(workspaceRoot);
    const projectRoot = gradlew ? path.dirname(gradlew) : workspaceRoot;
    const folders = [{ uri: { fsPath: workspaceRoot } }];
    if (projectRoot !== workspaceRoot) {
        folders.push({ uri: { fsPath: projectRoot } });
    }
    const modules = (0, grails_module_detector_1.detectGrailsModules)(folders, configuredModules);
    const sourcePaths = collectDebugSourcePaths(workspaceRoot, modules);
    if (projectRoot !== workspaceRoot) {
        for (const extra of collectDebugSourcePaths(projectRoot, modules)) {
            if (!sourcePaths.includes(extra)) {
                sourcePaths.push(extra);
            }
        }
    }
    const bootModule = pickBootRunModule(modules);
    const kind = detectProjectKind(workspaceRoot, modules, projectRoot);
    return {
        kind,
        projectRoot,
        gradlew,
        launchTask: kind === 'grails' ? 'bootRun' : kind === 'unknown' ? undefined : 'run',
        launchModule: kind === 'grails' ? bootModule?.name : undefined,
        sourcePaths
    };
}
function collectDebugSourcePaths(workspaceRoot, modules = []) {
    const paths = [];
    for (const module of modules) {
        for (const sourcePath of module.sourcePaths) {
            pushUnique(paths, sourcePath);
        }
    }
    for (const relative of ROOT_SOURCE_CANDIDATES) {
        const candidate = path.join(workspaceRoot, relative);
        if (fs.existsSync(candidate)) {
            pushUnique(paths, candidate);
        }
    }
    return paths;
}
function buildGradleDebugCommand(project, input = {}, initScriptDir) {
    if (!project.gradlew) {
        return undefined;
    }
    const task = (input.task || project.launchTask || 'bootRun').trim();
    const module = (input.module || project.launchModule || '').trim();
    const gradleTask = task.includes(':')
        ? task
        : module
            ? `:${module}:${task}`
            : task;
    const port = parseDebugPort(input.port);
    const jdwpSuspend = input.jdwpSuspend === 'y' ? 'y' : 'n';
    const gradleArgs = input.gradleArgs || [];
    const consoleMode = input.gradleConsole === 'plain' ? 'plain' : 'rich';
    const consoleFlag = gradleArgs.some(arg => arg === '--console=plain' || arg.startsWith('--console='))
        ? []
        : [`--console=${consoleMode}`];
    const bootDebug = bootRunDebugJvmFlags(gradleTask, gradleArgs, input.useBootRunDebugJvm);
    if (!initScriptDir) {
        throw new Error('Code Groovy debug requires an extension storage directory for the Gradle init script.');
    }
    fs.mkdirSync(initScriptDir, { recursive: true });
    const initFile = path.join(initScriptDir, `code-groovy-jdwp-${port}-${process.pid}.gradle`);
    try {
        fs.writeFileSync(initFile, gradleJavaExecJdwpInitScript(port, gradleTask, jdwpSuspend), { mode: 0o600 });
    }
    catch (error) {
        const message = error instanceof Error ? error.message : String(error);
        throw new Error(`Could not write Gradle JDWP init script: ${message}`);
    }
    return {
        command: project.gradlew,
        args: [gradleTask, ...consoleFlag, ...bootDebug, '-I', initFile, ...gradleArgs],
        cwd: project.projectRoot
    };
}
/**
 * Spring Boot 2.2+ bootRun accepts `--debug-jvm`; many Grails/Gradle setups reject it (Gradle exit 1).
 * Off by default — JDWP comes from the init script on JavaExec bootRun/run.
 */
function bootRunDebugJvmFlags(gradleTask, gradleArgs = [], enabled = false) {
    if (!enabled || !isBootRunLikeGradleTask(gradleTask)) {
        return [];
    }
    if (gradleArgs.some(arg => arg === '--debug-jvm' || arg === '-debug-jvm')) {
        return [];
    }
    return ['--debug-jvm'];
}
function isBootRunLikeGradleTask(gradleTask) {
    return /(?:^|:)(?:bootRun|run)$/i.test(gradleTask.trim());
}
function jdwpAgentLib(port = exports.DEFAULT_DEBUG_PORT, suspend = 'n') {
    // Use 127.0.0.1 — `address=*:port` breaks on some JVMs (gethostbyname: unknown host).
    const suspendFlag = suspend === 'y' ? 'y' : 'n';
    return `-agentlib:jdwp=transport=dt_socket,server=y,suspend=${suspendFlag},address=127.0.0.1:${port}`;
}
function gradleJavaExecJdwpInitScript(port = exports.DEFAULT_DEBUG_PORT, gradleTaskPath = ':web:bootRun', suspend = 'n') {
    const agent = jdwpAgentLib(port, suspend).replace(/\\/g, '\\\\').replace(/'/g, "\\'");
    const taskPath = gradleTaskPath.replace(/\\/g, '\\\\').replace(/'/g, "\\'");
    return `
def codeGroovyJdwpAgent = '${agent}'
def codeGroovyTargetTaskPath = '${taskPath}'

gradle.taskGraph.whenReady { graph ->
  def target = graph.allTasks.find { it.path == codeGroovyTargetTaskPath }
  if (target instanceof org.gradle.api.tasks.JavaExec) {
    target.doFirst {
      if ((target.jvmArgs ?: []).any { it.toString().contains('jdwp') }) {
        return
      }
      target.jvmArgs(codeGroovyJdwpAgent)
    }
  }
}
`.trim() + '\n';
}
function summarizeGradleFailure(output) {
    if (/Unknown command-line option '--debug-jvm'/i.test(output)) {
        return 'Gradle rejected --debug-jvm for this project. Leave codeGroovy.debug.useBootRunDebugJvm disabled (default).';
    }
    const what = /\* What went wrong:\s*\n(?:(?:\* )?([^\n]+(?:\n(?!\* ).+)*))/i.exec(output);
    if (what?.[1]) {
        return what[1].trim().split('\n').slice(0, 4).join(' ').slice(0, 400);
    }
    if (/BUILD FAILED/i.test(output) || /FAILURE: Build failed/i.test(output)) {
        return 'Gradle build failed — see Code Groovy Debug output for details.';
    }
    return undefined;
}
function toJavaAttachConfig(input, sourcePaths, defaultName = 'Groovy: Attach') {
    const projectName = (input.projectName || '').trim();
    return {
        type: 'java',
        request: 'attach',
        name: input.name || defaultName,
        hostName: (input.hostName || 'localhost').trim() || 'localhost',
        port: parseDebugPort(input.port),
        sourcePaths: input.sourcePaths?.length ? uniquePaths(input.sourcePaths) : uniquePaths(sourcePaths),
        stopOnEntry: false,
        ...(projectName ? { projectName } : {})
    };
}
function pickJavaProjectName(input) {
    const configured = input.configured?.trim();
    if (configured) {
        return configured;
    }
    const jdtNames = input.jdtNames || [];
    const preferred = [
        input.launchModule?.trim(),
        input.projectRoot ? path.basename(input.projectRoot) : undefined
    ].filter((name) => Boolean(name));
    for (const name of preferred) {
        if (jdtNames.includes(name)) {
            return name;
        }
    }
    for (const name of preferred) {
        const match = jdtNames.find(candidate => candidate === name
            || candidate.endsWith(`.${name}`)
            || candidate.endsWith(`-${name}`));
        if (match) {
            return match;
        }
    }
    return preferred[0] || jdtNames[0];
}
function defaultLaunchName(kind) {
    if (kind === 'grails') {
        return 'Groovy: Launch Grails';
    }
    if (kind === 'micronaut') {
        return 'Groovy: Launch Micronaut';
    }
    return 'Groovy: Launch';
}
function defaultRequest(kind, hasGradlew) {
    return kind !== 'unknown' && hasGradlew ? 'launch' : 'attach';
}
function isJdwpListening(output) {
    return /Listening for transport dt_socket/i.test(output);
}
/** True once Gradle has started bootRun/run (app JVM may not be up yet). */
function hasGradleAppTaskStarted(output) {
    const task = lastGradleTask(output);
    return task !== undefined && isBootOrRunTask(task);
}
/** Total time to wait for Gradle compile + bootRun JVM + JDWP (first run can be slow). */
function gradleStartupTimeoutMs(configuredMs) {
    if (typeof configuredMs === 'number' && Number.isFinite(configuredMs) && configuredMs > 0) {
        return configuredMs;
    }
    return 600000;
}
function isAppRunning(output) {
    return /Grails application running at/i.test(output)
        || /Started \S+ in \d+(?:\.\d+)? seconds/i.test(output)
        || /Tomcat started on port/i.test(output)
        || /Netty started on port/i.test(output)
        || /Startup completed in/i.test(output);
}
/** Best URL to open when the app is ready (Grails / Spring Boot log lines). */
function extractAppReadyUrl(output) {
    const grails = /Grails application running at (https?:\/\/[^\s]+)/i.exec(output);
    if (grails?.[1]) {
        return normalizeBrowserUrl(grails[1]);
    }
    const spring = /Started \S+ in \d+(?:\.\d+)? seconds/i.test(output)
        ? /Tomcat started on port\(s\): (\d+)/i.exec(output)
        : null;
    if (spring?.[1]) {
        return `http://localhost:${spring[1]}`;
    }
    const netty = /Netty started on port(?:\(s\))?: (\d+)/i.exec(output);
    if (netty?.[1]) {
        return `http://localhost:${netty[1]}`;
    }
    return undefined;
}
function normalizeBrowserUrl(raw) {
    const trimmed = raw.trim().replace(/[)\]},.;]+$/, '');
    try {
        const parsed = new URL(trimmed);
        return parsed.toString().replace(/\/$/, '') || trimmed;
    }
    catch {
        return trimmed;
    }
}
function resolveAppServerUrl(output, configured) {
    const fromConfig = configured?.trim();
    if (fromConfig) {
        return normalizeBrowserUrl(fromConfig);
    }
    return extractAppReadyUrl(output);
}
function readGradleDebugStatus(output) {
    if (/BUILD FAILED/i.test(output) || /FAILURE: Build failed/i.test(output)) {
        return { phase: 'failed', message: 'Gradle build failed' };
    }
    if (isAppRunning(output)) {
        const url = extractAppReadyUrl(output);
        return {
            phase: 'running',
            message: url ? `Application ready at ${url}` : 'Application is running'
        };
    }
    if (isJdwpListening(output)) {
        return { phase: 'jdwp', message: 'Debug port open, attaching…' };
    }
    const task = lastGradleTask(output);
    if (task && isBootOrRunTask(task)) {
        return { phase: 'compiled', message: 'Build finished, starting app…', task };
    }
    if (task) {
        return {
            phase: isCompileLikeTask(task) ? 'compiling' : 'starting',
            message: `Gradle ${task}`,
            task
        };
    }
    return { phase: 'starting', message: 'Starting Gradle…' };
}
function lastGradleTask(output) {
    const re = /> Task (:[^\s]+)/g;
    let last;
    let match;
    while ((match = re.exec(output)) !== null) {
        last = match[1];
    }
    return last;
}
function isBootOrRunTask(task) {
    return /:(?:[\w.-]+:)*(?:bootRun|run)$/i.test(task);
}
function isCompileLikeTask(task) {
    return /compile|classes|jar|war|processResources/i.test(task);
}
function buildInitialDebugConfigurations() {
    return [
        {
            type: 'groovy',
            request: 'launch',
            name: 'Groovy: Launch Grails',
            port: exports.DEFAULT_DEBUG_PORT
        },
        {
            type: 'groovy',
            request: 'attach',
            name: 'Groovy: Attach',
            hostName: 'localhost',
            port: exports.DEFAULT_DEBUG_PORT
        }
    ];
}
function dynamicDebugConfigurations(generated, existingLaunchConfigs) {
    if ((existingLaunchConfigs || []).some(config => config.type === 'groovy')) {
        return [];
    }
    return generated;
}
function detectProjectKind(workspaceRoot, modules, projectRoot) {
    if (fs.existsSync(path.join(workspaceRoot, 'grails-app')) || modules.some(module => fs.existsSync(module.grailsAppPath))) {
        return 'grails';
    }
    const buildText = readBuildScripts(projectRoot) + readBuildScripts(workspaceRoot);
    if (/\bmicronaut\b/i.test(buildText)) {
        return 'micronaut';
    }
    if (findGradleWrapper(workspaceRoot)
        || fs.existsSync(path.join(projectRoot, 'build.gradle'))
        || fs.existsSync(path.join(projectRoot, 'build.gradle.kts'))) {
        return 'gradle';
    }
    return 'unknown';
}
function pickBootRunModule(modules) {
    for (const name of PREFERRED_BOOT_MODULES) {
        const match = modules.find(module => module.name === name && fs.existsSync(module.grailsAppPath));
        if (match) {
            return match;
        }
    }
    return modules.find(module => fs.existsSync(module.grailsAppPath));
}
function readBuildScripts(root) {
    let text = '';
    for (const name of ['build.gradle', 'build.gradle.kts', 'settings.gradle', 'settings.gradle.kts']) {
        const full = path.join(root, name);
        if (!fs.existsSync(full)) {
            continue;
        }
        try {
            text += `\n${fs.readFileSync(full, 'utf8')}`;
        }
        catch {
            // ignore unreadable build files
        }
    }
    return text;
}
function pushUnique(items, value) {
    const normalized = path.normalize(value);
    if (!items.includes(normalized)) {
        items.push(normalized);
    }
}
function uniquePaths(items) {
    const result = [];
    for (const item of items) {
        pushUnique(result, item);
    }
    return result;
}
const BUILD_OUTPUT_SOURCE_CACHE = new Map();
const GRAILS_APP_SOURCE_DIRS = [
    'controllers',
    'domain',
    'services',
    'taglib',
    'jobs',
    'init',
    'utils',
    'conf'
];
/** Gradle/Grails copies resources under `bin/default` (and sometimes `bin/main`); JDT may open those instead of `grails-app`. */
function remapGradleBuildOutputToSource(filePath) {
    if (!filePath) {
        return filePath;
    }
    const normalized = filePath.replace(/\\/g, '/');
    const match = /^(.*)\/bin\/(main|test|default|integrationTest)\/(.+)$/i.exec(normalized);
    if (!match) {
        return filePath;
    }
    const projectRoot = match[1];
    const outputKind = match[2].toLowerCase();
    const relative = match[3];
    const cacheKey = `${projectRoot}|${outputKind}|${relative}`;
    if (BUILD_OUTPUT_SOURCE_CACHE.has(cacheKey)) {
        return BUILD_OUTPUT_SOURCE_CACHE.get(cacheKey);
    }
    const mapped = resolveBuildOutputSource(projectRoot, outputKind, relative) || filePath;
    BUILD_OUTPUT_SOURCE_CACHE.set(cacheKey, mapped);
    return mapped;
}
function resolveBuildOutputSource(projectRoot, outputKind, relative) {
    const preserved = path.join(projectRoot, relative);
    if (isUsableSourceFile(preserved)) {
        return preserved;
    }
    for (const root of sourceRootsForBuildOutput(projectRoot, outputKind)) {
        const candidate = path.join(root, relative);
        if (isUsableSourceFile(candidate)) {
            return candidate;
        }
    }
    return findSourceByRelativeSuffix(projectRoot, relative);
}
function sourceRootsForBuildOutput(projectRoot, outputKind) {
    if (outputKind === 'test' || outputKind === 'integrationtest') {
        return [
            path.join(projectRoot, 'src', 'test', 'groovy'),
            path.join(projectRoot, 'src', 'test', 'unit', 'groovy'),
            path.join(projectRoot, 'src', 'test', 'integration', 'groovy'),
            path.join(projectRoot, 'src', 'integration-test', 'groovy'),
            path.join(projectRoot, 'src', 'test', 'java'),
            path.join(projectRoot, 'src', 'integration-test', 'java')
        ];
    }
    const roots = GRAILS_APP_SOURCE_DIRS.map(dir => path.join(projectRoot, 'grails-app', dir));
    roots.push(path.join(projectRoot, 'src', 'main', 'groovy'), path.join(projectRoot, 'src', 'main', 'java'));
    return roots;
}
function findSourceByRelativeSuffix(projectRoot, relative) {
    const suffix = relative.replace(/\\/g, '/');
    const hits = [];
    for (const baseName of ['grails-app', 'src']) {
        collectFilesEndingWith(path.join(projectRoot, baseName), suffix, hits);
        if (hits.length > 1) {
            return undefined;
        }
    }
    return hits[0];
}
function collectFilesEndingWith(dir, suffix, hits) {
    if (!fs.existsSync(dir) || hits.length > 1) {
        return;
    }
    let entries;
    try {
        entries = fs.readdirSync(dir, { withFileTypes: true });
    }
    catch {
        return;
    }
    for (const entry of entries) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) {
            collectFilesEndingWith(full, suffix, hits);
            if (hits.length > 1) {
                return;
            }
            continue;
        }
        if (full.replace(/\\/g, '/').endsWith(`/${suffix}`) && isUsableSourceFile(full)) {
            hits.push(full);
        }
    }
}
function isUsableSourceFile(filePath) {
    try {
        return fs.existsSync(filePath) && fs.statSync(filePath).isFile() && !/[/\\]bin[/\\]/i.test(filePath);
    }
    catch {
        return false;
    }
}
//# sourceMappingURL=groovy_debug_logic.js.map