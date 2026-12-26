# IAM Web Frontend

React, TypeScript, and Vite frontend foundation for the IAM platform.

## Architecture

- `src/app`: application composition, providers, query client, and route integration.
- `src/components`: reusable UI, layout, shared, and data-table components. `ui` contains shadcn-compatible primitives.
- `src/features`: feature-owned modules. Future IAM features should keep their components, hooks, services, schemas, and types here.
- `src/lib`: framework-independent utilities, Axios, constants, permission helpers, and `cn`.
- `src/i18n`: i18next setup and English/Khmer resources.
- `src/hooks`, `src/services`, `src/schemas`, `src/types`: shared code only when it is genuinely cross-feature.
- `src/styles`: global styles and design tokens.

Existing screens remain available during the foundation migration. New business functionality should be added feature-by-feature, not to the root application files.

## Commands

```bash
npm run dev
npm run lint
npm test
npm run build
npx playwright test
```
