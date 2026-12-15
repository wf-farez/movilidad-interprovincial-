interface ConfigRuntime {
  apiUrl: string;
  estiloMapa: string;
}

const cfg = (globalThis as unknown as { MOVILIDAD_CONFIG?: ConfigRuntime }).MOVILIDAD_CONFIG;

export const CONFIG: ConfigRuntime = {
  apiUrl: cfg?.apiUrl ?? 'http://localhost:8080',
  estiloMapa: cfg?.estiloMapa ?? 'https://tiles.openfreemap.org/styles/liberty',
};

export const wsUrl = () => CONFIG.apiUrl.replace(/^http/, 'ws') + '/ws';
