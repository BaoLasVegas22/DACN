import '../portal.css';
import '../notifications.css';
import '../ai.css';
import Providers from './providers';
import JobBot from '../components/JobBot';
import '../styles.css';

export const metadata = {
  title: 'Đăng ký tài khoản | JobConnect',
  description: 'Tạo tài khoản JobConnect để bắt đầu hành trình tìm việc và kết nối với những cơ hội nghề nghiệp phù hợp.',
};

export const viewport = { themeColor: '#0c343a' };

export default function RootLayout({ children }) {
  return (
    <html lang="vi">
      <body><Providers>{children}<JobBot /></Providers></body>
    </html>
  );
}
