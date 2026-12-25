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
const vscode = __importStar(require("vscode"));
const symbol_parser_1 = require("./groovy/symbol_parser");
class GoDocumentSymbolProvider {
    provideDocumentSymbols(document, token) {
        const parsed = (0, symbol_parser_1.parseDocumentSymbols)(document.getText(), document.uri.fsPath);
        const symbols = [];
        for (const cls of parsed.classes) {
            symbols.push(toSymbol(cls.simpleName, vscode.SymbolKind.Class, cls.line, cls.endLine));
        }
        for (const field of parsed.fields) {
            if (field.classMember === false) {
                continue;
            }
            symbols.push(toSymbol(field.name, vscode.SymbolKind.Field, field.line, field.line));
        }
        for (const method of parsed.methods) {
            symbols.push(toSymbol(method.name, vscode.SymbolKind.Method, method.line, method.line));
        }
        return symbols;
    }
}
function toSymbol(name, kind, startLine, endLine) {
    const range = new vscode.Range(new vscode.Position(startLine, 0), new vscode.Position(endLine, 0));
    return new vscode.SymbolInformation(name, kind, range);
}
exports.default = GoDocumentSymbolProvider;
