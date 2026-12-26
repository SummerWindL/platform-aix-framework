import { CircleAlert } from 'lucide-react';

export function UrgentBanner({
  notice,
  signs,
}: {
  notice: string | null | undefined;
  signs: string[];
}) {
  if (!notice) {
    return null;
  }
  return (
    <section className="urgent-banner" role="alert" aria-live="assertive">
      <div className="urgent-banner__icon" aria-hidden="true">
        <CircleAlert size={26} strokeWidth={1.8} />
      </div>
      <div className="urgent-banner__body">
        <p className="urgent-banner__eyebrow">紧急提示 · SAFETY FIRST</p>
        <h2>这不是可以等一等的情况。</h2>
        <p>{notice}</p>
        {signs.length > 0 ? (
          <div className="urgent-banner__signs">
            {signs.map((sign) => (
              <span key={sign}>{sign}</span>
            ))}
          </div>
        ) : null}
      </div>
    </section>
  );
}
