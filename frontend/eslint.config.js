import reactHooks from 'eslint-plugin-react-hooks';
import { defineConfig } from 'eslint/config';
import ts from 'typescript-eslint';

export default defineConfig(
  { ignores: ['dist', 'src/api/tipos.ts'] },
  ts.configs.recommended,
  reactHooks.configs.flat.recommended,
  {
    rules: {
      'no-restricted-syntax': [
        'error',
        {
          selector: "JSXAttribute[name.name='dangerouslySetInnerHTML']",
          message: 'Textos de usuários são sempre mostrados como texto: HTML montado à mão abre espaço para scripts.',
        },
      ],
    },
  },
);
