/** @type {import('next').NextConfig} */
const nextConfig = {
  async rewrites() {
    const backendUrl = (process.env.BACKEND_URL || 'http://127.0.0.1:8081').replace(/\/$/, '');
    return [{ source: '/api/auth/:path*', destination: `${backendUrl}/api/auth/:path*` }];
  },
  async redirects() {
    return [
      { source: '/dang-ky.html', destination: '/dang-ky', permanent: false },
      { source: '/dang-nhap.html', destination: '/dang-nhap', permanent: false },
    ];
  },
};

export default nextConfig;
