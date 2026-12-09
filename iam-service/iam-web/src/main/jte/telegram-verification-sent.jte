
@param kh.edu.istad.iam.web.i18n.Messages messages
@param String language

<!doctype html>
<html lang="${language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <title>${messages.get("telegram.verificationSentTitle")}</title>
</head>

<body>
<main>
    <h1>${messages.get("telegram.verificationSentTitle")}</h1>

    <p>${messages.get("telegram.verificationSentText")}</p>

    <a href="/login">
        ${messages.get("common.backToLogin")}
    </a>
</main>
</body>
</html>
