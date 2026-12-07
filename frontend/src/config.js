const API_BASE = import.meta.env.VITE_API_BASE || (import.meta.env.PROD ? 'https://letmecook-java-backend.onrender.com/api' : '/api');
export default API_BASE;
