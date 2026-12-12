import stylistic from "@stylistic/eslint-plugin";
import parser from "@typescript-eslint/parser";
import typescript from "@typescript-eslint/eslint-plugin";

export default [{
  files: ["src/**/*.ts", "tests/**/*.ts"],
  languageOptions: { parser },
  plugins: { "@stylistic": stylistic, "@typescript-eslint": typescript },
  rules: {
    "curly": "error",
    "eqeqeq": "error",
    "no-var": "error",
    "@typescript-eslint/no-redeclare": ["error", { ignoreDeclarationMerge: true }],
    "@typescript-eslint/explicit-member-accessibility": [
      "error", { overrides: { constructors: "off" } }
    ],
    "@stylistic/brace-style": ["error", "1tbs", { allowSingleLine: true }],
    "@stylistic/comma-spacing": "error",
    "@stylistic/no-trailing-spaces": "error",
    "@stylistic/quotes": ["error", "double", { avoidEscape: true, allowTemplateLiterals: "always" }],
    "@stylistic/semi": ["error", "always"],
    "@stylistic/space-infix-ops": "error",
    "@stylistic/spaced-comment": ["error", "always", { markers: ["/", "*"] }],
    "@stylistic/type-annotation-spacing": "error"
  }
}];
