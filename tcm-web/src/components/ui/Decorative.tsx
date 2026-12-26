import clsx from 'clsx';

export function PulseLine({ className }: { className?: string }) {
  return (
    <svg
      className={clsx('pulse-line', className)}
      viewBox="0 0 640 44"
      fill="none"
      aria-hidden="true"
      preserveAspectRatio="none"
    >
      <path d="M0 22H236" />
      <path d="M236 22C250 22 252 13 259 13C268 13 270 31 279 31C288 31 289 5 300 5C311 5 313 39 324 39C335 39 336 22 347 22H640" />
    </svg>
  );
}

export function FourDiagnosisOrbit() {
  return (
    <div className="diagnosis-orbit" aria-hidden="true">
      <div className="diagnosis-orbit__outer" />
      <div className="diagnosis-orbit__inner" />
      <div className="diagnosis-orbit__center">
        <span>四</span>
        <span>诊</span>
      </div>
      <div className="diagnosis-orbit__dot diagnosis-orbit__dot--1">
        <b>望</b>
        <i>观神</i>
      </div>
      <div className="diagnosis-orbit__dot diagnosis-orbit__dot--2">
        <b>闻</b>
        <i>听声</i>
      </div>
      <div className="diagnosis-orbit__dot diagnosis-orbit__dot--3">
        <b>问</b>
        <i>询症</i>
      </div>
      <div className="diagnosis-orbit__dot diagnosis-orbit__dot--4">
        <b>切</b>
        <i>候脉</i>
      </div>
      <span className="diagnosis-orbit__note diagnosis-orbit__note--a">望而知之谓之神</span>
      <span className="diagnosis-orbit__note diagnosis-orbit__note--b">切而知之谓之巧</span>
    </div>
  );
}

export function ChapterMark({ index, label }: { index: string; label: string }) {
  return (
    <div className="chapter-mark" aria-hidden="true">
      <span className="chapter-mark__index">{index}</span>
      <span className="chapter-mark__line" />
      <span className="chapter-mark__label">{label}</span>
    </div>
  );
}
