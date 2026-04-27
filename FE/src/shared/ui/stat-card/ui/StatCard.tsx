import './StatCard.css';

type StatCardProps = {
  label: string;
  value: string;
  tone?: string;
};

export function StatCard({ label, value, tone = 'green' }: StatCardProps) {
  return (
    <article className={`stat-card stat-card--${tone}`}>
      <span>{label}</span>
      <strong>{value}</strong>
    </article>
  );
}
