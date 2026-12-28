"use strict";
// Example
// {
//   name: "some_method",
//   type: "def",
//   start_line: 2,
//   end_line: 5
// }
Object.defineProperty(exports, "__esModule", { value: true });
class FileParser {
    constructor(fileText) {
        this.fileText = fileText;
        this.lines = this.fileText.split("\n");
    }
    symbol_informations() {
        var blocks = [];
        this.lines.forEach((line, index) => {
            let lineParse = new LineParse(line);
            if (lineParse.isBlock()) {
                let blockType = lineParse.getBlockType();
                var block = {
                    name: lineParse.getBlockName(blockType),
                    start_line: index,
                    type: blockType,
                    end_line: index
                };
                blocks = [...blocks, block];
            }
            else if (lineParse.isAFieldBlock()) {
                blocks = [...blocks, {
                    name: lineParse.getBlockName("field"),
                    start_line: index,
                    type: "field",
                    end_line: index
                }];
            }
        });
        return this.getPermitedBlocks(blocks);
    }
    getPermitedBlocks(blocks) {
        return blocks.filter((block) => ((block.end_line || block.end_line === 0) &&
            _.includes(["def", "class", "closure", "field"], block.type) &&
            !!block.name));
    }
    dependences() {
        var blocks = [];
        this.lines.forEach((line, index) => {
            let lineParse = new LineParse(line);
            if (lineParse.isDependenceInjection()) {
                if (!this.first_line && this.first_line !== 0)
                    this.first_line = index;
                var block = {
                    line: line,
                    start_line: index,
                };
                blocks = [...blocks, block];
            }
        });
        return blocks;
    }
}
exports.default = FileParser;
/** TagLib / field closures: `def myTag = { attrs, body ->` */
const closureRegEx = /^\s*(?:(?:public|private|protected)\s+)?def\s+([A-Za-z_]\w*)\s*=\s*\{/;
/**
 * Methods with optional modifiers, return type (including generics like List<Map>),
 * name, parameter list, and opening brace.
 */
const functionRegEx = /^\s*(?:(?:public|private|protected|static|final|synchronized|abstract)\s+)*(?:def|[A-Za-z_][\w.]*(?:\s*<[^>{;]+>)?)\s+([A-Za-z_]\w*)\s*\([^)]*\)\s*(?:throws\s+[\w$.,\s]+)?\s*\{/;
const fieldRegEx = /^\s*(?:(?:public|private|protected|static|final|transient)\s+)*(?:def|[A-Za-z_][\w.]*(?:\s*<[^>{;]+>)?(?:\[\])?)\s+([A-Za-z_]\w*)\s*(?:=|;|$)/;
const dependeceRegEx = /def+\s+.*Service/i;
class LineParse {
    constructor(line) { this.line = line; }
    isAClassBlock() { return /class /.test(this.line); }
    isAClosureBlock() { return closureRegEx.test(this.line); }
    isAFunctionBlock() {
        if (this.isAClosureBlock()) {
            return false;
        }
        return this.line.match(functionRegEx);
    }
    isAFieldBlock() {
        if (this.isAClassBlock() || this.isAClosureBlock() || this.isAFunctionBlock()) {
            return false;
        }
        const trimmed = this.line.trim();
        if (!trimmed || trimmed.startsWith("package ") || trimmed.startsWith("import ") || trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("@")) {
            return false;
        }
        return fieldRegEx.test(this.line);
    }
    isDependenceInjection() {
        return this.line.match(dependeceRegEx);
    }
    isBlock() {
        return (this.isAClassBlock() ||
            this.isAClosureBlock() ||
            this.isAFunctionBlock());
    }
    getBlockType() {
        if (this.isAClassBlock()) {
            return "class";
        }
        if (this.isAClosureBlock()) {
            return "closure";
        }
        if (this.isAFunctionBlock()) {
            return "def";
        }
        return undefined;
    }
    getBlockName(blockType) {
        if (blockType == "class") {
            return this.line.replace(/.*\bclass\b/, "").replace("{", "").trim();
        }
        if (blockType == "closure") {
            const match = this.line.match(closureRegEx);
            return match ? match[1] : undefined;
        }
        if (blockType == "def") {
            const match = this.line.match(functionRegEx);
            return match ? match[1] : undefined;
        }
        if (blockType == "field") {
            const match = this.line.match(fieldRegEx);
            return match ? match[1] : undefined;
        }
        return undefined;
    }
}
const _ = {
    includes: (array, value) => (array.indexOf(value) != -1)
};
//# sourceMappingURL=file_parser.js.map