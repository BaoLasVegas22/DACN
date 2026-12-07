/** @type {import('next').NextConfig} */
const nextConfig = {
  async rewrites() {
    const backendUrl = (process.env.BACKEND_URL || 'http://127.0.0.1:8081').replace(/\/$/, '');
    return [
      { source: '/api/auth/:path*', destination: `${backendUrl}/api/auth/:path*` },
      { source: '/api/home', destination: `${backendUrl}/api/home` },
      { source: '/api/jobs/:path*', destination: `${backendUrl}/api/jobs/:path*` },
      { source: '/api/companies/:path*', destination: `${backendUrl}/api/companies/:path*` },
      { source: '/api/recruitment/:path*', destination: `${backendUrl}/api/recruitment/:path*` },
      { source: '/api/applications/:path*', destination: `${backendUrl}/api/applications/:path*` },
      { source: '/api/employer/:path*', destination: `${backendUrl}/api/employer/:path*` },
      { source: '/api/candidate/:path*', destination: `${backendUrl}/api/candidate/:path*` },
      { source: '/api/interviews/:path*', destination: `${backendUrl}/api/interviews/:path*` },
      { source: '/api/ai/:path*', destination: `${backendUrl}/api/ai/:path*` },
      { source: '/api/admin/:path*', destination: `${backendUrl}/api/admin/:path*` },
    ];
  },
  async redirects() {
    return [
      { source: '/trang-chu.html', destination: '/', permanent: false },
      { source: '/tim-viec-lam.html', destination: '/tim-viec-lam', permanent: false },
      { source: '/dang-ky.html', destination: '/dang-ky', permanent: false },
      { source: '/dang-nhap.html', destination: '/dang-nhap', permanent: false },
    ];
  },
};

export default nextConfig;
