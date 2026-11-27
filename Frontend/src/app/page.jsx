import { Home } from '../components/Home';
import '../home.css';

export const metadata = {
  title: 'JobConnect — Tuyển dụng thông minh',
  description: 'Khám phá việc làm theo kỹ năng và địa điểm, kết nối với doanh nghiệp và tìm bước tiến tiếp theo trong sự nghiệp.',
};

export default async function HomePage({ searchParams }) {
  return <Home search={await searchParams} />;
}
