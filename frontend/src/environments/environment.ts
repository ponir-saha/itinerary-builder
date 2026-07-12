const apiUrl = typeof window !== 'undefined' && window.location.port === '4200'
  ? 'http://localhost:9090/api'
  : `${window.location.origin}/api`;

export const environment = {
  apiUrl
};
