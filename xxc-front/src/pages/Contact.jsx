import { useEffect, useMemo, useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { contactApi } from '../lib/api'
import { INSTAGRAM, PHONES, TELEGRAM, botLink } from '../config/site'
import { useLang } from '../i18n/useLang'
import Icon from '../components/ui/Icon'
import PageHeader from '../components/ui/PageHeader'

// Serverdagi CSP eval'ni taqiqlaydi (Caddyfile), zod uni sinab ko'rmasin
z.config({ jitless: true })

// Backend cheklovlari bilan bir xil (app.contact.max-files, multipart.max-file-size)
const MAX_FILES = 5
const MAX_FILE_SIZE = 10 * 1024 * 1024
const TYPES = ['ORDER', 'PURCHASE', 'PARTNERSHIP', 'OTHER']

const buildSchema = (v) => z.object({
  name: z.string().trim().min(2, v.name).max(200, v.name),
  phone: z.string().trim().regex(/^\+?[\d\s\-()]{9,20}$/, v.phone),
  email: z.string().email(v.email).optional().or(z.literal('')),
  type: z.enum(TYPES),
  message: z.string().max(5000, v.message).optional(),
  website: z.string().optional(), // honeypot
})

function Field({ id, label, hint, error, children }) {
  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block font-medium">
        {label}{hint && <span className="font-normal text-ink-3"> ({hint})</span>}
      </label>
      {children}
      {error && <p id={`${id}-error`} className="mt-1.5 text-danger">{error}</p>}
    </div>
  )
}

function FilePreview({ file, onRemove }) {
  const { t } = useLang()
  const isImage = file.type.startsWith('image/')
  const url = useMemo(() => (isImage ? URL.createObjectURL(file) : null), [file, isImage])

  return (
    <li className="relative size-24 border border-line bg-white">
      {url
        ? <img src={url} alt={file.name} onLoad={() => URL.revokeObjectURL(url)} className="h-full w-full object-cover" />
        : <span className="flex h-full flex-col items-center justify-center gap-1 p-2 text-center text-xs break-all text-ink-2">
            <Icon name="certificate" size={24} /> {file.name.length > 22 ? `${file.name.slice(0, 19)}…` : file.name}
          </span>}
      <button type="button" onClick={onRemove} aria-label={t.contact.attachRemove(file.name)}
        className="absolute top-0 right-0 flex size-8 items-center justify-center bg-lojuvard text-white hover:bg-terrakota-deep">
        <Icon name="close" size={16} strokeWidth={2.25} />
      </button>
    </li>
  )
}

export default function Contact() {
  const { t } = useLang()
  const c = t.contact
  // Mahsulot yoki ish oynasidan kelinganda: { about: nomi, type: 'ORDER' | 'PURCHASE' }
  const { state } = useLocation()
  const [files, setFiles] = useState([])
  const [fileNotice, setFileNotice] = useState(null)
  const [status, setStatus] = useState('idle') // idle | sending | sent | error | rate
  const successRef = useRef(null)

  const { register, handleSubmit, reset, formState: { errors } } = useForm({
    resolver: zodResolver(buildSchema(c.validation)),
    defaultValues: {
      name: '', phone: '+998 ', email: '', website: '',
      type: TYPES.includes(state?.type) ? state.type : 'ORDER',
      message: state?.about ? c.about(state.about) : '',
    },
  })

  useEffect(() => { if (status === 'sent') successRef.current?.focus() }, [status])

  const addFiles = (e) => {
    const picked = Array.from(e.target.files)
    e.target.value = ''
    const tooBig = picked.filter((f) => f.size > MAX_FILE_SIZE)
    const next = [...files, ...picked.filter((f) => f.size <= MAX_FILE_SIZE)]
    setFiles(next.slice(0, MAX_FILES))
    setFileNotice(tooBig.length ? c.attachTooBig(tooBig.map((f) => f.name).join(', '))
      : next.length > MAX_FILES ? c.attachTooMany : null)
  }

  const onSubmit = async (data) => {
    setStatus('sending')
    try {
      const formData = new FormData()
      formData.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }))
      files.forEach((f) => formData.append('files', f))
      await contactApi.submit(formData)
      setFiles([])
      setFileNotice(null)
      reset({ name: '', phone: '+998 ', email: '', website: '', type: 'ORDER', message: '' })
      setStatus('sent')
    } catch (err) {
      setStatus(err.response?.status === 429 ? 'rate' : 'error')
    }
  }

  const fieldProps = (name) => ({
    id: name, ...register(name), className: 'field',
    'aria-invalid': Boolean(errors[name]), 'aria-describedby': errors[name] ? `${name}-error` : undefined,
  })

  const channels = [[c.telegram, [TELEGRAM]], [c.instagram, [INSTAGRAM]]]

  return (
    <>
      <PageHeader title={c.title} description={c.desc} />

      <section className="wrap grid items-start gap-x-16 gap-y-12 pb-20 md:pb-28 lg:grid-cols-[1.6fr_1fr]">
        {status === 'sent' ? (
          <div ref={successRef} tabIndex={-1} className="border border-line bg-white p-8 outline-none md:p-12">
            <Icon name="checkCircle" size={48} className="text-ok" />
            <h2 className="mt-4 font-heading text-4xl text-lojuvard">{c.successTitle}</h2>
            <p className="mt-2 text-lg text-ink-2">{c.successDesc}</p>
            <button type="button" onClick={() => setStatus('idle')} className="btn btn-outline mt-8">{c.newRequest}</button>
          </div>
        ) : (
          <form onSubmit={handleSubmit(onSubmit)} noValidate className="grid gap-6">
            <fieldset>
              <legend className="mb-2 font-medium">{c.type}</legend>
              <div className="grid grid-cols-2 gap-1 md:grid-cols-4">
                {TYPES.map((type) => (
                  <label key={type} className="flex min-h-14 cursor-pointer items-center justify-center border-[1.5px] border-[#B9C1D1] bg-white px-3 py-2 text-center leading-tight font-medium transition-colors hover:border-lojuvard has-checked:border-lojuvard has-checked:bg-lojuvard has-checked:text-white has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-feruza-deep">
                    <input type="radio" value={type} {...register('type')} className="sr-only" />
                    {c.types[type]}
                  </label>
                ))}
              </div>
            </fieldset>

            <div className="grid gap-6 sm:grid-cols-2">
              <Field id="name" label={c.name} error={errors.name?.message}>
                <input {...fieldProps('name')} autoComplete="name" placeholder={c.namePlaceholder} />
              </Field>
              <Field id="phone" label={c.phone} error={errors.phone?.message}>
                <input {...fieldProps('phone')} type="tel" inputMode="tel" autoComplete="tel" placeholder="+998 90 123 45 67" />
              </Field>
            </div>

            <Field id="message" label={c.message} error={errors.message?.message}>
              <textarea {...fieldProps('message')} rows={5} placeholder={c.messagePlaceholder} />
            </Field>

            <Field id="email" label={c.email} hint={c.optional} error={errors.email?.message}>
              <input {...fieldProps('email')} type="email" autoComplete="email" />
            </Field>

            <div>
              <p className="font-medium">{c.attach} <span className="font-normal text-ink-3">({c.optional})</span></p>
              <p className="text-ink-3">{c.attachHint}</p>
              <ul className="mt-3 flex flex-wrap gap-1">
                {files.map((file) => (
                  <FilePreview key={`${file.name}-${file.size}-${file.lastModified}`} file={file}
                    onRemove={() => { setFiles((prev) => prev.filter((f) => f !== file)); setFileNotice(null) }} />
                ))}
                {files.length < MAX_FILES && (
                  <li>
                    <label className="flex size-24 cursor-pointer flex-col items-center justify-center gap-1 border-[1.5px] border-dashed border-ink-3 p-1 text-center text-sm leading-tight font-medium text-lojuvard transition-colors hover:border-lojuvard hover:bg-sir-2 has-focus-visible:outline-2 has-focus-visible:outline-feruza-deep">
                      <Icon name="camera" size={24} /> {c.attachBtn}
                      <input type="file" multiple accept="image/*,application/pdf" onChange={addFiles} className="sr-only" />
                    </label>
                  </li>
                )}
              </ul>
              {fileNotice && <p role="alert" className="mt-2 text-danger">{fileNotice}</p>}
            </div>

            {/* Honeypot: odamlar ko'rmaydi, spam-botlar to'ldiradi */}
            <input type="text" {...register('website')} tabIndex={-1} autoComplete="off" aria-hidden="true"
              className="absolute -left-[10000px] size-px opacity-0" />

            {(status === 'error' || status === 'rate') && (
              <p role="alert" className="border-l-4 border-danger bg-danger/8 px-4 py-3">{status === 'rate' ? c.errorRate : c.error}</p>
            )}

            <button type="submit" disabled={status === 'sending'} className="btn btn-primary sm:justify-self-start sm:px-12">
              {status === 'sending' ? c.sending : c.submit}
            </button>
          </form>
        )}

        <aside className="bg-lojuvard p-7 text-white md:p-9">
          <h2 className="font-heading text-3xl">{c.directTitle}</h2>
          <a href={botLink()} target="_blank" rel="noreferrer" className="btn btn-on-dark mt-6 w-full">
            <Icon name="telegram" size={20} /> {t.common.telegram}
          </a>
          <dl className="mt-8 grid gap-5">
            <div>
              <dt className="text-feruza-light">{c.phoneLabel}</dt>
              {PHONES.map(({ label, href }) => (
                <dd key={href} className="text-lg"><a href={href} className="hover:underline">{label}</a></dd>
              ))}
            </div>
            {channels.map(([label, [{ label: value, href }]]) => (
              <div key={label}>
                <dt className="text-feruza-light">{label}</dt>
                <dd className="text-lg"><a href={href} target="_blank" rel="noreferrer" className="hover:underline">{value}</a></dd>
              </div>
            ))}
            <div><dt className="text-feruza-light">{c.addressLabel}</dt><dd className="text-lg">{c.address}</dd></div>
          </dl>
        </aside>
      </section>
    </>
  )
}
