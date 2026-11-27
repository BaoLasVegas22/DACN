import { JobSearch } from '../../components/JobSearch';
import '../../home.css';
import '../../jobs.css';

export const metadata = {
  title: 'Tìm việc làm | JobConnect',
  description: 'Tìm việc theo từ khóa, địa điểm, kỹ năng và kinh nghiệm. Khám phá công việc mới nhất và lưu những cơ hội bạn quan tâm.',
};

export default async function JobSearchPage({ searchParams }) {
  return <JobSearch search={await searchParams} />;
}
