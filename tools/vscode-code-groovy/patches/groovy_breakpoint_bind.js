"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.isGroovySourcePath = isGroovySourcePath;
exports.bindGroovyBreakpoints = bindGroovyBreakpoints;
exports.remapBoundSourcePath = remapBoundSourcePath;
const crypto = require("crypto");
const fs = require("fs");
const os = require("os");
const path = require("path");
const groovy_debug_logic_1 = require("./groovy_debug_logic");
const CLASS_OUTPUT_DIRS = [
    path.join("build", "classes", "groovy", "main"),
    path.join("build", "classes", "java", "main"),
    path.join("build", "classes", "groovy", "test"),
    path.join("bin", "main"),
    path.join("bin", "default")
];
function isGroovySourcePath(filePath) {
    return typeof filePath === "string" && /\.groovy$/i.test(filePath);
}
function remapBoundSourcePath(filePath, stubToGroovy) {
    if (!filePath || !stubToGroovy) {
        return filePath;
    }
    return stubToGroovy.get(path.resolve(filePath)) || filePath;
}
function bindGroovyBreakpoints(sourcePath, breakpoints) {
    const groovyPath = path.resolve((0, groovy_debug_logic_1.remapGradleBuildOutputToSource)(sourcePath) || sourcePath);
    if (!isGroovySourcePath(groovyPath) || !fs.existsSync(groovyPath)) {
        return undefined;
    }
    const projectRoot = findProjectRoot(groovyPath);
    if (!projectRoot) {
        return undefined;
    }
    const sourceText = fs.readFileSync(groovyPath, "utf8");
    const packageName = readPackageName(sourceText);
    const sourceFileName = path.basename(groovyPath);
    const lineCount = sourceText.split(/\r?\n/).length;
    const classes = loadSourceClasses(projectRoot, packageName, sourceFileName);
    if (!classes.length) {
        return undefined;
    }
    const stubDir = stubDirectory(groovyPath);
    fs.mkdirSync(stubDir, { recursive: true });
    const stubToGroovy = new Map();
    const groups = new Map();
    const resolved = [];
    for (const breakpoint of breakpoints || []) {
        const requestedLine = Number(breakpoint?.line);
        const bound = resolveBreakpointLine(classes, requestedLine);
        if (!bound) {
            resolved.push({
                original: breakpoint,
                line: requestedLine,
                className: undefined,
                stubPath: undefined
            });
            continue;
        }
        const stubPath = writeClassStub(stubDir, packageName, bound.classInfo, lineCount);
        stubToGroovy.set(path.resolve(stubPath), groovyPath);
        if (!groups.has(stubPath)) {
            groups.set(stubPath, {
                stubPath,
                className: bound.classInfo.binaryName,
                breakpoints: []
            });
        }
        const rewritten = {
            ...breakpoint,
            line: bound.line
        };
        groups.get(stubPath).breakpoints.push(rewritten);
        resolved.push({
            original: breakpoint,
            line: bound.line,
            className: bound.classInfo.binaryName,
            stubPath
        });
    }
    return {
        groovyPath,
        stubToGroovy,
        groups: [...groups.values()],
        resolved
    };
}
function resolveBreakpointLine(classes, requestedLine) {
    if (!Number.isInteger(requestedLine) || requestedLine <= 0) {
        return undefined;
    }
    const exact = pickClassForLine(classes, requestedLine);
    if (exact) {
        return { classInfo: exact, line: requestedLine };
    }
    const laterLines = [...new Set(classes.flatMap(item => [...item.lines]))]
        .filter(line => line > requestedLine)
        .sort((a, b) => a - b);
    for (const line of laterLines) {
        if (line - requestedLine > 8) {
            break;
        }
        const classInfo = pickClassForLine(classes, line);
        if (classInfo) {
            return { classInfo, line };
        }
    }
    return undefined;
}
function pickClassForLine(classes, line) {
    const owners = classes.filter(item => item.lines.has(line));
    if (!owners.length) {
        return undefined;
    }
    owners.sort((left, right) => specificity(right.binaryName) - specificity(left.binaryName));
    return owners[0];
}
function specificity(binaryName) {
    return (binaryName.match(/\$/g) || []).length;
}
function writeClassStub(stubDir, packageName, classInfo, lineCount) {
    const simpleName = classInfo.binaryName.split(".").pop();
    const stubPath = path.join(stubDir, `${simpleName.replace(/\$/g, "_")}.java`);
    const executable = classInfo.lines;
    const header = packageName
        ? `package ${packageName}; class ${simpleName} { void m() {${executable.has(1) ? " int __bp = 0;" : ""}`
        : `class ${simpleName} { void m() {${executable.has(1) ? " int __bp = 0;" : ""}`;
    const lines = [header];
    const lastLine = Math.max(lineCount, ...executable, 2);
    for (let line = 2; line <= lastLine; line++) {
        // Empty statements (`;`) are ignored by JDT ValidBreakpointLocationLocator,
        // which left Groovy breakpoints unverified. Use a real statement instead.
        lines.push(executable.has(line) ? "        int __bp = 0;" : "        //");
    }
    lines.push("    }");
    lines.push("}");
    fs.writeFileSync(stubPath, `${lines.join("\n")}\n`, "utf8");
    return stubPath;
}
function stubDirectory(groovyPath) {
    const hash = crypto.createHash("sha1").update(groovyPath).digest("hex").slice(0, 12);
    return path.join(os.tmpdir(), "code-groovy-bp-stubs", hash);
}
function findProjectRoot(filePath) {
    let dir = path.dirname(filePath);
    while (true) {
        if (fs.existsSync(path.join(dir, "build.gradle"))
            || fs.existsSync(path.join(dir, "settings.gradle"))
            || fs.existsSync(path.join(dir, "pom.xml"))) {
            return dir;
        }
        const parent = path.dirname(dir);
        if (parent === dir) {
            return undefined;
        }
        dir = parent;
    }
}
function readPackageName(sourceText) {
    const match = /^\s*package\s+([\w.]+)/m.exec(sourceText);
    return match ? match[1] : "";
}
function loadSourceClasses(projectRoot, packageName, sourceFileName) {
    const packageDir = packageName ? packageName.replace(/\./g, path.sep) : "";
    const prefix = sourceFileName.replace(/\.groovy$/i, "");
    const found = [];
    const seen = new Set();
    for (const relative of CLASS_OUTPUT_DIRS) {
        const dir = path.join(projectRoot, relative, packageDir);
        if (!fs.existsSync(dir)) {
            continue;
        }
        for (const entry of fs.readdirSync(dir)) {
            if (!entry.endsWith(".class")) {
                continue;
            }
            const base = entry.slice(0, -6);
            if (base !== prefix && !base.startsWith(`${prefix}$`)) {
                continue;
            }
            const classPath = path.join(dir, entry);
            if (seen.has(classPath)) {
                continue;
            }
            seen.add(classPath);
            const parsed = parseClassFile(classPath);
            if (!parsed || parsed.sourceFile !== sourceFileName) {
                continue;
            }
            found.push(parsed);
        }
    }
    return found;
}
function parseClassFile(classPath) {
    const buffer = fs.readFileSync(classPath);
    if (buffer.length < 10 || buffer.readUInt32BE(0) !== 0xcafebabe) {
        return undefined;
    }
    const cp = readConstantPool(buffer);
    let offset = cp.offset;
    offset += 2;
    const thisClassIndex = buffer.readUInt16BE(offset);
    offset += 4;
    const interfaces = buffer.readUInt16BE(offset);
    offset += 2 + interfaces * 2;
    offset = readMembers(buffer, offset, cp.entries).offset;
    const methods = readMembers(buffer, offset, cp.entries);
    offset = methods.offset;
    const classAttributes = readClassAttributes(buffer, offset, cp.entries);
    const binaryName = classNameFromIndex(cp.entries, thisClassIndex);
    if (!binaryName) {
        return undefined;
    }
    const lines = new Set();
    for (const method of methods.items) {
        for (const line of method.lines) {
            lines.add(line);
        }
    }
    return {
        binaryName: binaryName.replace(/\//g, "."),
        sourceFile: classAttributes.sourceFile,
        lines
    };
}
function readConstantPool(buffer) {
    const count = buffer.readUInt16BE(8);
    const entries = [null];
    let offset = 10;
    for (let i = 1; i < count; i++) {
        const tag = buffer[offset];
        offset += 1;
        switch (tag) {
            case 1: {
                const length = buffer.readUInt16BE(offset);
                offset += 2;
                entries[i] = { tag, value: buffer.slice(offset, offset + length).toString("utf8") };
                offset += length;
                break;
            }
            case 7:
            case 8:
            case 16:
            case 19:
            case 20:
                entries[i] = { tag, index: buffer.readUInt16BE(offset) };
                offset += 2;
                break;
            case 15:
                entries[i] = { tag };
                offset += 3;
                break;
            case 3:
            case 4:
            case 9:
            case 10:
            case 11:
            case 12:
            case 17:
            case 18:
                entries[i] = { tag };
                offset += 4;
                break;
            case 5:
            case 6:
                entries[i] = { tag };
                offset += 8;
                i += 1;
                break;
            default:
                throw new Error(`Unsupported constant pool tag ${tag} in ${buffer.length}-byte class file`);
        }
    }
    return { entries, offset };
}
function readMembers(buffer, offset, entries) {
    const count = buffer.readUInt16BE(offset);
    offset += 2;
    const items = [];
    for (let i = 0; i < count; i++) {
        offset += 6;
        const attributes = readRawAttributes(buffer, offset);
        offset = attributes.offset;
        const lines = [];
        for (const attribute of attributes.items) {
            if (utf8(entries, attribute.nameIndex) !== "Code") {
                continue;
            }
            lines.push(...readCodeLines(attribute.info, entries));
        }
        items.push({ lines });
    }
    return { items, offset };
}
function readRawAttributes(buffer, offset) {
    const count = buffer.readUInt16BE(offset);
    offset += 2;
    const items = [];
    for (let i = 0; i < count; i++) {
        const nameIndex = buffer.readUInt16BE(offset);
        const length = buffer.readUInt32BE(offset + 2);
        const start = offset + 6;
        items.push({ nameIndex, info: buffer.slice(start, start + length) });
        offset = start + length;
    }
    return { items, offset };
}
function readClassAttributes(buffer, offset, entries) {
    const raw = readRawAttributes(buffer, offset);
    let sourceFile;
    for (const attribute of raw.items) {
        if (utf8(entries, attribute.nameIndex) === "SourceFile" && attribute.info.length >= 2) {
            sourceFile = utf8(entries, attribute.info.readUInt16BE(0));
        }
    }
    return { sourceFile, offset: raw.offset };
}
function classNameFromIndex(entries, classIndex) {
    const classInfo = entries[classIndex];
    if (!classInfo || classInfo.tag !== 7) {
        return undefined;
    }
    return utf8(entries, classInfo.index);
}
function utf8(entries, index) {
    const entry = entries[index];
    return entry && entry.tag === 1 ? entry.value : undefined;
}
function readCodeLines(info, entries) {
    if (info.length < 8) {
        return [];
    }
    const codeLength = info.readUInt32BE(4);
    let offset = 8 + codeLength;
    if (info.length < offset + 2) {
        return [];
    }
    const exceptionCount = info.readUInt16BE(offset);
    offset += 2 + exceptionCount * 8;
    if (info.length < offset + 2) {
        return [];
    }
    const attributeCount = info.readUInt16BE(offset);
    offset += 2;
    const lines = [];
    for (let i = 0; i < attributeCount; i++) {
        if (info.length < offset + 6) {
            break;
        }
        const nameIndex = info.readUInt16BE(offset);
        const length = info.readUInt32BE(offset + 2);
        const start = offset + 6;
        if (utf8(entries, nameIndex) === "LineNumberTable" && length >= 2) {
            const tableLength = info.readUInt16BE(start);
            let cursor = start + 2;
            for (let n = 0; n < tableLength && cursor + 4 <= info.length; n++) {
                lines.push(info.readUInt16BE(cursor + 2));
                cursor += 4;
            }
        }
        offset = start + length;
    }
    return lines;
}
