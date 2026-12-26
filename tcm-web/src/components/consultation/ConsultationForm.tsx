import { zodResolver } from '@hookform/resolvers/zod';
import clsx from 'clsx';
import { ArrowRight, LoaderCircle, RotateCcw, Sparkles } from 'lucide-react';
import { useEffect, useMemo, type ReactNode } from 'react';
import { useForm, useWatch } from 'react-hook-form';

import type { IntakeTemplate, TcmConsultationRequest } from '../../api/types';
import { DIAGNOSIS_FIELDS, GENDER_OPTIONS, QUICK_SYMPTOMS } from '../../lib/constants';
import { toConsultationRequest } from '../../lib/form';
import { consultationFormSchema, type ConsultationFormValues } from '../../lib/validation';

interface FieldErrorProps {
  id: string;
  message?: string;
}

function FieldError({ id, message }: FieldErrorProps) {
  if (!message) {
    return null;
  }
  return (
    <p id={id} className="field__error" role="alert">
      {message}
    </p>
  );
}

export interface ConsultationFormProps {
  initialValues: ConsultationFormValues;
  template?: IntakeTemplate;
  isSubmitting: boolean;
  submitLabel?: string;
  submitHint?: string;
  errorMessage?: string | null;
  onSubmit: (payload: TcmConsultationRequest, values: ConsultationFormValues) => void;
  onValuesChange?: (values: ConsultationFormValues) => void;
  onCancel?: () => void;
  onClear?: () => void;
  autosaveNotice?: ReactNode;
  footerNote?: ReactNode;
}

export function ConsultationForm({
  initialValues,
  template,
  isSubmitting,
  submitLabel = '开始分析',
  submitHint = '提交后会在 岐黄知识库中做规则检索，约需数秒',
  errorMessage,
  onSubmit,
  onValuesChange,
  onCancel,
  onClear,
  autosaveNotice,
  footerNote,
}: ConsultationFormProps) {
  const {
    register,
    handleSubmit,
    formState: { errors },
    watch,
    setValue,
    getValues,
    reset,
    control,
  } = useForm<ConsultationFormValues>({
    resolver: zodResolver(consultationFormSchema),
    defaultValues: initialValues,
    mode: 'onBlur',
  });

  const chiefComplaint = useWatch({ control, name: 'chiefComplaint' }) ?? '';

  useEffect(() => {
    if (!onValuesChange) {
      return;
    }
    // react-hook-form watch() is intentionally used as a subscription; React Compiler is not enabled.
    // eslint-disable-next-line react-hooks/incompatible-library
    const subscription = watch((values) => {
      onValuesChange(values as ConsultationFormValues);
    });
    return () => subscription.unsubscribe();
  }, [watch, onValuesChange]);

  const placeholders = useMemo(() => {
    const map: Record<string, string> = {};
    template?.sections.forEach((section) => {
      section.fields.forEach((field) => {
        if (field.placeholder) {
          map[field.name] = field.placeholder;
        }
      });
    });
    return map;
  }, [template]);

  const addSymptom = (symptom: string) => {
    const current = getValues('chiefComplaint').trim();
    if (current.includes(symptom)) {
      return;
    }
    const next = current ? current + '、' + symptom : symptom;
    setValue('chiefComplaint', next, { shouldDirty: true, shouldValidate: true });
  };

  const clearDraft = () => {
    if (onClear) {
      if (typeof window !== 'undefined' && !window.confirm('确定清空当前表单吗？')) {
        return;
      }
      onClear();
    }
    reset({ ...initialValues, chiefComplaint: '', presentIllness: '', inspection: '', auscultation: '', inquiry: '', palpation: '', patientName: '', age: '', gender: '' });
  };

  return (
    <form
      className="consultation-form"
      onSubmit={handleSubmit((values) => onSubmit(toConsultationRequest(values), values))}
      noValidate
    >
      <section className="form-section" aria-labelledby="chief-heading">
        <div className="form-section__head">
          <p className="eyebrow">01 · CHIEF COMPLAINT</p>
          <h2 id="chief-heading">先说说，最困扰你的是什么？</h2>
          <p className="form-section__lead">用一两句话即可。时间、感觉、部位，都是有用的线索。</p>
        </div>

        <div className="field field--hero">
          <div className="field__label-row">
            <label htmlFor="chiefComplaint" className="field__label">
              主诉<span aria-hidden="true">*</span>
            </label>
            <span className="field__counter">{chiefComplaint.length} / 2000</span>
          </div>
          <textarea
            id="chiefComplaint"
            className="field__textarea field__textarea--chief"
            placeholder="例如：入睡困难、心悸乏力、纳差两周"
            maxLength={2000}
            aria-invalid={Boolean(errors.chiefComplaint)}
            aria-describedby={errors.chiefComplaint ? 'chiefComplaint-error' : 'chiefComplaint-hint'}
            {...register('chiefComplaint')}
          />
          <p id="chiefComplaint-hint" className="field__hint">
            不用写诊断，只要描述此刻的感受。
          </p>
          <FieldError id="chiefComplaint-error" message={errors.chiefComplaint?.message} />
        </div>

        <div className="quick-symptoms" aria-label="快捷添加症状词">
          <span className="quick-symptoms__label">常用词</span>
          <div className="quick-symptoms__list">
            {QUICK_SYMPTOMS.map((symptom) => {
              const used = chiefComplaint.includes(symptom);
              return (
                <button
                  type="button"
                  key={symptom}
                  className={clsx('chip', used && 'chip--used')}
                  onClick={() => addSymptom(symptom)}
                  disabled={used}
                  aria-label={'添加症状：' + symptom}
                >
                  {used ? '已添加 · ' : '+ '}
                  {symptom}
                </button>
              );
            })}
          </div>
        </div>

        <div className="field">
          <div className="field__label-row">
            <label htmlFor="presentIllness" className="field__label">
              现病史 <span className="field__optional">可选</span>
            </label>
          </div>
          <textarea
            id="presentIllness"
            className="field__textarea"
            placeholder={placeholders.presentIllness ?? '发病经过、症状变化、做过哪些检查或处理…'}
            maxLength={5000}
            {...register('presentIllness')}
          />
        </div>
      </section>

      <section className="form-section" aria-labelledby="four-heading">
        <div className="form-section__head">
          <p className="eyebrow">02 · FOUR EXAMINATIONS</p>
          <h2 id="four-heading">
            四诊合参 <span className="heading-aside">可稍后补</span>
          </h2>
          <p className="form-section__lead">知道多少写多少。舌象、脉象可以直接写肉眼/触感看到的内容。</p>
        </div>

        <div className="diagnosis-grid">
          {DIAGNOSIS_FIELDS.map((field) => {
            const error = errors[field.key]?.message;
            return (
              <div key={field.key} className="diagnosis-field">
                <div className="diagnosis-field__seal" aria-hidden="true">
                  {field.char}
                </div>
                <div className="diagnosis-field__body">
                  <div className="diagnosis-field__head">
                    <label htmlFor={field.key} className="field__label">
                      {field.label}
                    </label>
                    <span className="diagnosis-field__hint">{field.hint}</span>
                  </div>
                  <textarea
                    id={field.key}
                    className="field__textarea field__textarea--diag"
                    placeholder={placeholders[field.key] ?? field.fallbackPlaceholder}
                    maxLength={5000}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? field.key + '-error' : undefined}
                    {...register(field.key)}
                  />
                  <FieldError id={field.key + '-error'} message={error} />
                </div>
              </div>
            );
          })}
        </div>
      </section>

      <details className="basic-panel">
        <summary className="basic-panel__summary">
          <span>
            <span className="basic-panel__index">03</span> 基本信息
          </span>
          <span className="basic-panel__note">可选 · 只作记录，不参与评分</span>
        </summary>
        <div className="basic-panel__grid">
          <div className="field">
            <label htmlFor="patientName" className="field__label">
              姓名 <span className="field__optional">可选</span>
            </label>
            <input
              id="patientName"
              className="field__input"
              autoComplete="off"
              placeholder="例如：张女士"
              maxLength={64}
              {...register('patientName')}
            />
            <FieldError id="patientName-error" message={errors.patientName?.message} />
          </div>
          <div className="field">
            <label htmlFor="gender" className="field__label">
              性别 <span className="field__optional">可选</span>
            </label>
            <select id="gender" className="field__input field__select" {...register('gender')}>
              {GENDER_OPTIONS.map((option) => (
                <option key={option.value || 'none'} value={option.value}>
                  {option.label}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="age" className="field__label">
              年龄 <span className="field__optional">可选</span>
            </label>
            <input
              id="age"
              className="field__input"
              inputMode="numeric"
              placeholder="0-150"
              maxLength={3}
              aria-invalid={Boolean(errors.age)}
              aria-describedby={errors.age ? 'age-error' : undefined}
              {...register('age')}
            />
            <FieldError id="age-error" message={errors.age?.message} />
          </div>
        </div>
      </details>

      {errorMessage ? (
        <div className="form-error" role="alert">
          <strong>提交没有成功</strong>
          <span>{errorMessage}</span>
        </div>
      ) : null}

      <div className="form-actions">
        <button type="submit" className="btn btn--primary btn--lg" disabled={isSubmitting}>
          {isSubmitting ? (
            <LoaderCircle className="spin" size={18} aria-hidden="true" />
          ) : (
            <Sparkles size={18} aria-hidden="true" />
          )}
          {isSubmitting ? '正在检索 岐黄知识库…' : submitLabel}
          {!isSubmitting ? <ArrowRight size={18} aria-hidden="true" /> : null}
        </button>
        {onCancel ? (
          <button type="button" className="btn btn--ghost" onClick={onCancel} disabled={isSubmitting}>
            取消
          </button>
        ) : null}
        {onClear ? (
          <button type="button" className="btn btn--text" onClick={clearDraft} disabled={isSubmitting}>
            <RotateCcw size={15} aria-hidden="true" />
            清空草稿
          </button>
        ) : null}
      </div>
      <div className="form-actions__meta">
        <span>{isSubmitting ? '正在把症状线索与方剂、药材、典籍逐一比对…' : submitHint}</span>
        {autosaveNotice}
      </div>
      {footerNote ? <div className="form-footnote">{footerNote}</div> : null}
    </form>
  );
}
