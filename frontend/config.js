// Configuracion editable 
window.APP_CONFIG = {
  BFF_BASE_URL: "https://py6dyab0b9.execute-api.us-east-1.amazonaws.com/prod/api/bff",

  AZURE_AD: {
    enabled: true, 
    clientId: "c9d5747a-3e21-4453-be10-395d77a42ada",
    tenantId: "6488a9af-474a-46e9-a6bd-79dcad7b1f8d",
    redirectUri: window.location.origin,
    scopes: ["api://c9d5747a-3e21-4453-be10-395d77a42ada/acceso-usuario"]
  }
};

