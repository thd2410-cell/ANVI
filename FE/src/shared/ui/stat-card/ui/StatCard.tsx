import './StatCard.css';
import { AnimatedNumberText } from '../../AnimatedNumberText';

type StatCardProps = {
  label: string;
  value: string;
  tone?: string;
};

export function StatCard({ label, value, tone = 'green' }: StatCardProps) {
  return (
    <article className={`stat-card stat-card--${tone}`}>
      <span>{label}</span>
      <strong>
        <AnimatedNumberText value={value} />
      </strong>
    </article>
  );
}
