import "../i18n";
import "../styles/globals.css";
import { AppProviders } from "./providers";
import { AppRouter } from "./router";

export default function App() {
  return (
    <AppProviders>
      <AppRouter />
    </AppProviders>
  );
}
