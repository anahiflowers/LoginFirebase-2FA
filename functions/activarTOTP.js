const { initializeApp, applicationDefault } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");

initializeApp({
    credential: applicationDefault(),
    projectId: "loginfirebase-9fb2c"
});

async function activarTOTP() {
    try {
        const config = await getAuth()
            .projectConfigManager()
            .updateProjectConfig({
                multiFactorConfig: {
                    providerConfigs: [{
                        state: "ENABLED",
                        totpProviderConfig: {
                            adjacentIntervals: 1
                        }
                    }]
                }
            });

        console.log("TOTP habilitado correctamente");
        console.log(JSON.stringify(config.multiFactorConfig, null, 2));

    } catch (error) {
        console.error("Error:", error.message);
    }
}

activarTOTP();