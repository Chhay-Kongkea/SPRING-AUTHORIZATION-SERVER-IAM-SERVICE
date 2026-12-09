
@param kh.edu.istad.iam.web.i18n.Messages messages
@param String language
@param String token
@param String error
@param String csrfToken
@param String csrfParameterName

<!doctype html>
<html lang="${language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${messages.get("telegram.emailTitle")}</title>

    <style>
        body {
            font-family: Arial, sans-serif;
            background: #f5f3ff;
            display: grid;
            place-items: center;
            min-height: 100vh;
            margin: 0;
        }

        .card {
            background: white;
            padding: 32px;
            max-width: 420px;
            width: 90%;
            border-radius: 16px;
            box-shadow: 0 8px 30px #0001;
        }

        input {
            width: 100%;
            box-sizing: border-box;
            padding: 12px;
            margin: 8px 0 16px;
            border: 1px solid #ccc;
            border-radius: 8px;
        }

        button {
            width: 100%;
            padding: 12px;
            background: #6d28d9;
            color: white;
            border: 0;
            border-radius: 8px;
        }

        .error {
            color: #b91c1c;
        }
    </style>
</head>

<body>
<main class="card">
    <h1>${messages.get("telegram.emailTitle")}</h1>

    <p>${messages.get("telegram.emailInstructions")}</p>

    @if (!error.isBlank())
        <p class="error">${error}</p>
    @endif

    <form method="post" action="/auth/telegram/email">
        <input
                type="hidden"
                name="${csrfParameterName}"
                value="${csrfToken}"
        >

        <input
                type="hidden"
                name="token"
                value="${token}"
        >

        <label for="email">
            ${messages.get("common.email")}
        </label>

        <input
                id="email"
                name="email"
                type="email"
                autocomplete="email"
                required
        >

        <button type="submit">
            ${messages.get("telegram.sendVerification")}
        </button>
    </form>
</main>
</body>
</html>
