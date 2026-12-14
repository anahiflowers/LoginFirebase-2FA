const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

initializeApp({
    credential: applicationDefault(),
    projectId: "loginfirebase-9fb2c"
});

async function consultarMFA() {
    try {
        const config = await getAuth()
            .projectConfigManager()
            .getProjectConfig();

        console.log("Configuracion MFA actual:");
        console.log(JSON.stringify(config.multiFactorConfig, null, 2));

    } catch (error) {
        console.error("Error:", error.message);
    }
}

consultarMFA();