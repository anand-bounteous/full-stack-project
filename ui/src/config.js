// Empty string means same-origin (CloudFront routes /api to the ALB in AWS).
export const API_BASE = import.meta.env.VITE_API_BASE ?? 'http://localhost:8080';
