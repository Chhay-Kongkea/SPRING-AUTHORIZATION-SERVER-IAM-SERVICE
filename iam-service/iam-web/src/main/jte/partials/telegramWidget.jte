
@param kh.edu.istad.iam.web.i18n.Messages messages
@param String botUsername

@if (botUsername != null && !botUsername.isBlank())
    <div class="telegram-provider">
        <button
                class="telegram-login-button"
                type="button"
                id="telegramConnectButton"
                data-bot-username="{botUsername}"
                aria-controls="telegramWidgetHost"
                aria-expanded="false">

            <span class="telegram-login-content">
                <span class="telegram-login-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
                        <path
                                fill="currentColor"
                                d="M21.8 3.4 18.5 20c-.3 1.2-1 1.5-2 .9l-5.6-4.1-2.7 2.6c-.3.3-.5.5-1 .5l.4-5.7L18 6.3c.4-.4-.1-.6-.6-.2L6.2 13.2.8 11.5c-1.2-.4-1.2-1.2.2-1.7L21 2.1c.9-.3 1.7.2.8 1.3Z"/>
                    </svg>
                </span>

                <span class="telegram-login-text">
                    ${messages.get("login.continueWith", "Telegram")}
                </span>
            </span>
        </button>

        <div id="telegramWidgetHost" class="telegram-widget-host" hidden></div>
    </div>

    <style>
        .telegram-login-button {
            width: 100%;
            min-height: 47px;
            padding: 12px 15px;
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 11px;
            border: 1px solid #e0e5ed;
            border-radius: 12px;
            background: #fff;
            color: #202938;
            font-family: inherit;
            font-size: 14px;
            font-weight: 600;
            cursor: pointer;
            transition: border-color .2s ease, background-color .2s ease,
            color .2s ease, transform .2s ease;
        }

        .telegram-login-button:hover {
            border-color: #7c6cf2;
            background: #f8f7ff;
            color: #6c5ce7;
            transform: translateY(-1px);
        }

        .telegram-login-button:focus-visible {
            outline: 2px solid #7c6cf2;
            outline-offset: 3px;
        }

        .telegram-login-content {
            display: flex;
            align-items: center;
            justify-content: center;
            gap: 11px;
        }

        .telegram-login-icon {
            width: 20px;
            height: 20px;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            color: #229ED9;
            flex-shrink: 0;
        }

        .telegram-login-icon svg {
            width: 20px;
            height: 20px;
        }

        .telegram-widget-host {
            display: flex;
            justify-content: center;
            margin-top: 14px;
        }

        .telegram-widget-host[hidden] {
            display: none !important;
        }
    </style>

    <script>
        (function () {
            const button = document.getElementById("telegramConnectButton");
            const host = document.getElementById("telegramWidgetHost");

            if (!button || !host) return;

            button.addEventListener("click", function () {
                host.hidden = false;
                button.setAttribute("aria-expanded", "true");

                if (host.dataset.loaded === "true") return;

                const script = document.createElement("script");
                script.async = true;
                script.src = "https://telegram.org/js/telegram-widget.js?22";
                script.dataset.telegramLogin = button.dataset.botUsername;
                script.dataset.size = "large";
                script.dataset.userpic = "false";
                script.dataset.requestAccess = "write";
                script.dataset.onauth = "onTelegramAuth(user)";

                host.appendChild(script);
                host.dataset.loaded = "true";
            });

            window.onTelegramAuth = function (user) {
                const params = new URLSearchParams(user);
                window.location.href =
                    "/auth/telegram/callback?" + params.toString();
            };
        })();
    </script>
@endif
