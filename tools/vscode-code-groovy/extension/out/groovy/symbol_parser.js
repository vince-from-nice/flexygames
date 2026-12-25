"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.parseDocumentSymbols = parseDocumentSymbols;
exports.constructorDeclarations = constructorDeclarations;
const class_index_store_1 = require("./class_index_store");
const groovy_keywords_1 = require("./groovy_keywords");
const service_bean_1 = require("./service_bean");
const class_parser_1 = require("./class_parser");
const text_scan_logic_1 = require("./text_scan_logic");
const IDENTIFIER = '[A-Za-z_\\u00C0-\\uFFFF][\\w\\u00C0-\\uFFFF]*';
const ANNOTATIONS = '(?:@[\\w.]+(?:\\([^)]*\\))?\\s+)*';
const TYPE_MODIFIERS = '(?:(?:public|protected|private|static|final|abstract|sealed|non-sealed)\\s+)*';
const CLASS_START_RE = new RegExp(`^\\s*${ANNOTATIONS}${TYPE_MODIFIERS}(?:class|interface|trait|enum)\\s+${IDENTIFIER}`);
const CLASS_LINE_RE = new RegExp(`^\\s*${ANNOTATIONS}${TYPE_MODIFIERS}(class|interface|trait|enum)\\s+(${IDENTIFIER})(?:\\s*<[^{]*?>)?(?:\\s+extends\\s+([^{]+?))?(?:\\s+implements\\s+([^{]+?))?\\s*(?:\\{.*)?$`, 'd');
const MAX_HEADER_LINES = 6;
const MAX_DECLARATION_LINE_LENGTH = 2000;
const MODIFIER = '(?:public|protected|private|static|final|abstract|synchronized|default)';
const TYPE_PARAMETERS = '(?:<[^()]*?>\\s+)?';
const RETURN_TYPE = '(?:def|(?:void|boolean|byte|char|short|int|long|float|double|(?:[a-z_]\\w*\\.)*[A-Z][\\w.]*(?:<[^()]*>)?)(?:\\[\\])*)';
const METHOD_LINE_RE = new RegExp(`^\\s*${ANNOTATIONS}(?:(?:${MODIFIER}\\s+)*${TYPE_PARAMETERS}${RETURN_TYPE}|(?:${MODIFIER}\\s+)*${MODIFIER})\\s+(${IDENTIFIER})\\s*\\(`, 'd');
const FIELD_LINE_RE = /^\s*(?:(?:public|protected|private|static|final)\s+)*([A-Z][A-Za-z0-9_]*)\s+([a-zA-Z_]\w*)\s*(?:=|;|$)/;
const SERVICE_INJECT_RE = /^\s*def\s+([a-z][A-Za-z0-9_]*Service)\s*(?:=|;|$)/;
const DEF_FIELD_RE = /^\s*def\s+([A-Za-z_]\w*)\s*(?:=(?!\s*\{)|;|$)/;
const CLOSURE_FIELD_RE = /^\s*(?:(?:public|protected|private|static|final)\s+)*def\s+([A-Za-z_]\w*)\s*=\s*\{/;
const TYPED_FIELD_RE = /^\s*(?:(?:public|protected|private|static|final)\s+)*([A-Z][A-Za-z0-9_]*)\s+([a-zA-Z_]\w*)\s*=/;
const PRIMITIVE_FIELD_RE = /^\s*(?:(?:public|protected|private|static|final|transient)\s+)*(?:boolean|byte|char|short|int|long|float|double)\s+([A-Za-z_]\w*)\s*(?:=|;|$)/;
function splitTypeList(raw) {
    if (!raw) {
        return [];
    }
    let withoutGenerics = raw;
    while (/<[^<>]*>/.test(withoutGenerics)) {
        withoutGenerics = withoutGenerics.replace(/<[^<>]*>/g, '');
    }
    return withoutGenerics.split(',').map(part => part.trim()).filter(part => /^[A-Za-z_][\w.]*$/.test(part));
}
function parseDocumentSymbols(text, sourcePath, maskedText = (0, text_scan_logic_1.maskNonCode)(text)) {
    const packageName = (0, class_parser_1.parsePackageName)(text);
    const lines = (0, text_scan_logic_1.splitLines)(maskedText);
    const originalLines = (0, text_scan_logic_1.splitLines)(text);
    const lineStarts = (0, text_scan_logic_1.lineStartOffsets)(maskedText);
    const classes = [];
    const methods = [];
    const fields = [];
    const { braces: depths, parens: parenDepths } = (0, text_scan_logic_1.depthsAtLineStarts)(maskedText);
    const isClassMemberLine = (line) => openClasses.length > 0 && parenDepths[line] === 0 && depths[line] === openClasses[openClasses.length - 1].bodyDepth;
    const scriptClassFqn = packageName ? `${packageName}.${inferScriptClassName(sourcePath)}` : inferScriptClassName(sourcePath);
    const openClasses = [];
    const enumConstants = [];
    const constructors = [];
    const constructorPatterns = new Map();
    let enumReadingConstants;
    let currentClassFqn = scriptClassFqn;
    for (let i = 0; i < lines.length; i++) {
        const line = lines[i];
        const lineStart = lineStarts[i];
        while (openClasses.length > 0 && openClasses[openClasses.length - 1].endLine < i) {
            openClasses.pop();
            currentClassFqn = openClasses[openClasses.length - 1]?.fqn ?? scriptClassFqn;
        }
        const trimmed = line.trim();
        if (!trimmed || trimmed.startsWith('//') || line.length > MAX_DECLARATION_LINE_LENGTH) {
            continue;
        }
        const classMatch = CLASS_START_RE.test(line) ? matchClassHeader(lines, i) : undefined;
        if (classMatch) {
            const kind = classMatch[1];
            const simpleName = classMatch[2];
            const enclosing = openClasses[openClasses.length - 1];
            const fqn = enclosing ? `${enclosing.fqn}.${simpleName}` : packageName ? `${packageName}.${simpleName}` : simpleName;
            const column = matchIndices(classMatch)[2][0];
            const symbol = {
                simpleName,
                fqn,
                packageName,
                kind,
                line: i,
                column: column >= 0 ? column : 0,
                endLine: (0, text_scan_logic_1.closingBraceLine)(maskedText, lineStart + Math.max(column, 0), i) ?? lines.length - 1,
                bodyDepth: (depths[i] ?? 0) + 1,
                extendsTypes: splitTypeList(classMatch[3]),
                implementsTypes: splitTypeList(classMatch[4]),
                sourcePath
            };
            classes.push(symbol);
            openClasses.push(symbol);
            constructorPatterns.set(symbol, constructorPattern(simpleName));
            currentClassFqn = fqn;
            const bodyStart = line.indexOf('{', column);
            let membersFrom = bodyStart >= 0 ? bodyStart + 1 : -1;
            if (kind === 'enum') {
                enumReadingConstants = symbol;
                const constantsEnd = bodyStart >= 0 ? readEnumConstants(line, originalLines[i] ?? line, bodyStart + 1, i, symbol, enumConstants) : undefined;
                if (constantsEnd !== undefined) {
                    enumReadingConstants = undefined;
                }
                membersFrom = constantsEnd ?? -1;
            }
            if (membersFrom >= 0) {
                const member = METHOD_LINE_RE.exec(line.slice(membersFrom));
                if (member && !(0, groovy_keywords_1.isGroovyKeyword)(member[1])) {
                    methods.push({ name: member[1], line: i, column: membersFrom + matchIndices(member)[1][0], classFqn: fqn, sourcePath });
                }
            }
            continue;
        }
        const owner = openClasses[openClasses.length - 1];
        const ownerConstructorPattern = owner ? constructorPatterns.get(owner) : undefined;
        let constructorColumn;
        if (owner && ownerConstructorPattern && depths[i] === owner.bodyDepth && parenDepths[i] === 0) {
            constructorColumn = constructorColumnFor(line, ownerConstructorPattern);
            if (constructorColumn !== undefined) {
                constructors.push({
                    classFqn: owner.fqn,
                    line: i,
                    column: constructorColumn,
                    parameterCount: argumentCountAt(line, originalLines[i] ?? line, constructorColumn + owner.simpleName.length)
                });
            }
        }
        if (enumReadingConstants) {
            if (owner !== enumReadingConstants) {
                enumReadingConstants = undefined;
            }
            else if (depths[i] === owner.bodyDepth && parenDepths[i] === 0) {
                if (METHOD_LINE_RE.test(line) || FIELD_LINE_RE.test(line) || TYPED_FIELD_RE.test(line) || SERVICE_INJECT_RE.test(line)
                    || constructorColumn !== undefined) {
                    enumReadingConstants = undefined;
                }
                else {
                    if (readEnumConstants(line, originalLines[i] ?? line, 0, i, owner, enumConstants) !== undefined) {
                        enumReadingConstants = undefined;
                    }
                    continue;
                }
            }
        }
        if (constructorColumn !== undefined) {
            continue;
        }
        const methodMatch = METHOD_LINE_RE.exec(line);
        if (methodMatch) {
            const name = methodMatch[1];
            if (!(0, groovy_keywords_1.isGroovyKeyword)(name)) {
                methods.push({
                    name,
                    line: i,
                    column: matchIndices(methodMatch)[1][0],
                    classFqn: currentClassFqn,
                    sourcePath
                });
            }
            continue;
        }
        const closureMatch = line.match(CLOSURE_FIELD_RE);
        if (closureMatch && isClassMemberLine(i)) {
            methods.push({
                name: closureMatch[1],
                line: i,
                column: line.indexOf(closureMatch[1]),
                classFqn: currentClassFqn,
                sourcePath
            });
            continue;
        }
        const defFieldMatch = line.match(DEF_FIELD_RE);
        if (defFieldMatch && isClassMemberLine(i)) {
            const fieldName = defFieldMatch[1];
            fields.push({
                name: fieldName,
                typeName: "def",
                line: i,
                column: line.indexOf(fieldName),
                classFqn: currentClassFqn,
                classMember: true
            });
            continue;
        }
        const serviceMatch = line.match(SERVICE_INJECT_RE);
        if (serviceMatch) {
            const serviceName = serviceMatch[1];
            const typeName = (0, service_bean_1.classNameForBean)(serviceName);
            const column = line.indexOf(serviceName);
            fields.push({
                name: serviceName,
                typeName,
                line: i,
                column: column >= 0 ? column : 0,
                classFqn: currentClassFqn,
                classMember: isClassMemberLine(i)
            });
            continue;
        }
        const typedField = line.match(TYPED_FIELD_RE) ?? line.match(FIELD_LINE_RE);
        if (typedField) {
            const typeName = typedField[1];
            const name = typedField[2];
            const column = line.indexOf(name, line.indexOf(typeName) + typeName.length);
            fields.push({
                typeName,
                name,
                line: i,
                column: column >= 0 ? column : 0,
                classFqn: currentClassFqn,
                classMember: isClassMemberLine(i)
            });
            continue;
        }
        const primitiveField = line.match(PRIMITIVE_FIELD_RE);
        if (primitiveField && isClassMemberLine(i)) {
            fields.push({
                typeName: "primitive",
                name: primitiveField[1],
                line: i,
                column: line.indexOf(primitiveField[1]),
                classFqn: currentClassFqn,
                classMember: true
            });
        }
    }
    if (classes.length === 0 && (methods.length > 0 || fields.length > 0)) {
        const scriptName = inferScriptClassName(sourcePath);
        const fqn = packageName ? `${packageName}.${scriptName}` : scriptName;
        classes.push({
            simpleName: scriptName,
            fqn,
            packageName,
            kind: 'class',
            line: 0,
            column: 0,
            endLine: lines.length - 1,
            bodyDepth: 0,
            extendsTypes: [],
            implementsTypes: [],
            sourcePath
        });
    }
    return { packageName, classes, methods, fields, enumConstants, constructors };
}
function constructorDeclarations(symbols, sourcePath) {
    return symbols.constructors.map(constructor => ({
        name: (0, class_index_store_1.simpleNameFromFqn)(constructor.classFqn),
        line: constructor.line,
        column: constructor.column,
        classFqn: constructor.classFqn,
        sourcePath
    }));
}
function readEnumConstants(line, originalLine, from, lineNo, owner, constants) {
    const scan = (0, text_scan_logic_1.scanTopLevel)(line.slice(from));
    let offset = 0;
    for (const part of scan.parts) {
        const match = part.match(/^\s*(?:@[\w.]+(?:\([^)]*\))?\s+)*([A-Za-z_]\w*)\s*(?=\(|\{|\}|$)/);
        if (match) {
            const column = from + offset + part.indexOf(match[1]);
            constants.push({
                name: match[1],
                line: lineNo,
                column,
                enumFqn: owner.fqn,
                argumentCount: argumentCountAt(line, originalLine, column + match[1].length)
            });
        }
        offset += part.length + 1;
    }
    if (scan.terminator >= 0) {
        return from + scan.terminator + 1;
    }
    return scan.blockEnd >= 0 ? -1 : undefined;
}
function matchClassHeader(lines, start) {
    let header = lines[start];
    for (let next = start + 1; !header.includes('{') && next < lines.length && next <= start + MAX_HEADER_LINES; next++) {
        const continuation = lines[next].trim();
        if (!/^(?:extends|implements|,|\{|[A-Za-z_][\w.]*\s*(?:<|,|\{|$))/.test(continuation)) {
            break;
        }
        header += ' ' + lines[next];
    }
    return CLASS_LINE_RE.exec(header) ?? undefined;
}
function matchIndices(match) {
    return match.indices;
}
function argumentCountAt(maskedLine, originalLine, afterName) {
    const openParen = afterName + (maskedLine.slice(afterName).match(/^\s*/)?.[0].length ?? 0);
    if (maskedLine[openParen] !== '(') {
        return 0;
    }
    let depth = 0;
    for (let i = openParen; i < maskedLine.length; i++) {
        const ch = maskedLine[i];
        if (ch === '(') {
            depth++;
        }
        else if (ch === ')') {
            depth--;
            if (depth === 0) {
                const inside = originalLine.slice(openParen + 1, i);
                return inside.trim() ? (0, text_scan_logic_1.scanTopLevel)(maskedLine.slice(openParen + 1, i), '').parts.length : 0;
            }
        }
    }
    return undefined;
}
function constructorPattern(className) {
    return new RegExp(`^(\\s*(?:(?:public|protected|private)\\s+)?)${(0, text_scan_logic_1.escapeRegExp)(className)}\\s*\\(`);
}
function constructorColumnFor(line, pattern) {
    const match = line.match(pattern);
    return match ? match[1].length : undefined;
}
function inferScriptClassName(sourcePath) {
    if (!sourcePath) {
        return 'Script';
    }
    const base = sourcePath.replace(/\\/g, '/').split('/').pop() ?? 'Script';
    return base.replace(/\.(groovy|java)$/, '');
}
//# sourceMappingURL=symbol_parser.js.map