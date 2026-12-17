// Configuracion editable 
window.APP_CONFIG = {
  // En local apunta al BFF (puerto 8080). En AWS reemplazar por la URL de API Gateway o EC2.
  BFF_BASE_URL: "http://107.22.53.204:8080/api/bff",

  AZURE_AD: {
    enabled: true, 
    clientId: "c9d5747a-3e21-4453-be10-395d77a42ada",
    tenantId: "6488a9af-474a-46e9-a6bd-79dcad7b1f8d",
    redirectUri: window.location.origin,
    scopes: ["api://c9d5747a-3e21-4453-be10-395d77a42ada/acceso-usuario"]
  }
};

