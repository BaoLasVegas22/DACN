import Providers from './providers';
import '../styles.css';

export const metadata = {
  title: 'Đăng ký tài khoản | JobConnect',
  description: 'Tạo tài khoản JobConnect để bắt đầu hành trình tìm việc và kết nối với những cơ hội nghề nghiệp phù hợp.',
};

export const viewport = { themeColor: '#17865c' };

export default function RootLayout({ children }) {
  return (
    <html lang="vi">
      <body><Providers>{children}</Providers></body>
    </html>
  );
}
