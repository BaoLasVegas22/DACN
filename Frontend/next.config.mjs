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
