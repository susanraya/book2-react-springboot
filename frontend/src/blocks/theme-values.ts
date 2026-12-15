import type { SlotTheme } from "./types";

export const slotTheme: SlotTheme = {
  AuthForm: {
    error: "text-[13px] text-red-600",
    field: "flex flex-col gap-[4px]",
    form: "flex flex-col gap-[16px]",
    input:
      "h-[40px] w-full px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] placeholder:text-[var(--brand-fg-muted)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    label: "text-[13px] text-[var(--brand-fg-muted)]",
    link: "text-[13px] text-[var(--brand-fg-muted)] underline underline-offset-4 rounded-[4px] transition-colors duration-200 ease-in-out hover:text-[var(--brand-fg)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    notice: "mt-[16px] text-[13px] text-[var(--brand-fg-muted)]",
    root: "w-full max-w-[400px] mx-auto my-[40px] p-[24px] bg-[var(--brand-surface)] border border-[var(--brand-border)] rounded-[6px] shadow-[rgba(0,0,0,0.08)_0px_8px_12px_0px] font-[family-name:var(--brand-font-body)] text-[var(--brand-fg)]",
    sso: "flex flex-col gap-[8px] mt-[16px] pt-[16px] border-t border-[var(--brand-border)]",
    ssoButton:
      "h-[40px] w-full px-[16px] text-[14px] rounded-full bg-[var(--brand-surface)] text-[var(--brand-fg)] border border-[var(--brand-border)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    submit:
      "h-[40px] w-full px-[16px] text-[14px] rounded-full bg-[var(--brand-primary)] text-[var(--brand-bg)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-accent)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)] focus-visible:ring-offset-2",
    title:
      "text-[24px] leading-tight mb-[24px] text-[var(--brand-fg)] font-[family-name:var(--brand-font-heading)]",
  },
  DataForm: {
    actions:
      "flex items-center justify-end gap-[8px] pt-[16px] border-t border-[var(--brand-border)]",
    checkbox:
      "h-[16px] w-[16px] rounded-[4px] border border-[var(--brand-border)] bg-[var(--brand-bg)] accent-[var(--brand-primary)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    error: "text-[13px] text-red-600",
    field: "flex flex-col gap-[4px]",
    input:
      "h-[40px] w-full px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] placeholder:text-[var(--brand-fg-muted)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    label: "text-[13px] text-[var(--brand-fg-muted)]",
    notice: "text-[13px] text-[var(--brand-fg-muted)]",
    root: "w-full max-w-[1024px] mx-auto p-[24px] flex flex-col gap-[16px] bg-[var(--brand-surface)] border border-[var(--brand-border)] rounded-[6px] font-[family-name:var(--brand-font-body)] text-[var(--brand-fg)] shadow-[rgba(0,0,0,0.12)_0px_2px_4px_0px]",
    select:
      "h-[40px] w-full px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    submit:
      "h-[40px] px-[24px] text-[14px] rounded-full bg-[var(--brand-primary)] text-[var(--brand-bg)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-accent)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)] focus-visible:ring-offset-2",
    textarea:
      "w-full min-h-[96px] p-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] placeholder:text-[var(--brand-fg-muted)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
  },
  DataList: {
    action:
      "h-[32px] px-[16px] text-[13px] rounded-full border border-[var(--brand-border)] bg-[var(--brand-surface)] text-[var(--brand-fg)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    badge:
      "inline-flex items-center px-[12px] py-[4px] text-[13px] rounded-full bg-[var(--brand-primary)] text-[var(--brand-bg)]",
    empty: "py-[40px] text-center text-[14px] text-[var(--brand-fg-muted)]",
    error: "py-[24px] text-center text-[14px] text-red-600",
    image: "h-[40px] w-[40px] shrink-0 rounded-[6px] object-cover bg-[var(--brand-bg)]",
    item: "flex items-center gap-[16px] p-[16px] bg-[var(--brand-surface)] border border-[var(--brand-border)] rounded-[6px] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    itemMeta: "ml-auto text-[13px] text-[var(--brand-fg-muted)]",
    itemSubtitle: "text-[14px] text-[var(--brand-fg-muted)]",
    itemTitle: "text-[16px] text-[var(--brand-fg)] font-[family-name:var(--brand-font-heading)]",
    list: "flex flex-col gap-[8px]",
    root: "w-full max-w-[1024px] mx-auto flex flex-col gap-[16px] font-[family-name:var(--brand-font-body)] text-[var(--brand-fg)]",
    search:
      "h-[40px] w-full px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] placeholder:text-[var(--brand-fg-muted)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    skeleton:
      "h-[40px] w-full rounded-[6px] bg-[var(--brand-neutral)]/20 animate-pulse motion-reduce:animate-none",
  },
  DataTable: {
    cell: "px-[16px] py-[12px] text-[14px] text-[var(--brand-fg)] align-middle",
    empty: "px-[16px] py-[40px] text-center text-[14px] text-[var(--brand-fg-muted)]",
    error: "px-[16px] py-[24px] text-center text-[14px] text-red-600",
    filter:
      "h-[40px] px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    head: "border-b border-[var(--brand-border)] bg-[var(--brand-bg)]",
    headCell: "px-[16px] py-[12px] text-left text-[13px] font-medium text-[var(--brand-fg-muted)]",
    pageButton:
      "h-[32px] min-w-[32px] px-[12px] text-[13px] rounded-full border border-[var(--brand-border)] text-[var(--brand-fg)] bg-[var(--brand-surface)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)] disabled:opacity-40",
    pagination:
      "flex items-center justify-end gap-[8px] p-[16px] border-t border-[var(--brand-border)]",
    root: "w-full max-w-[1024px] mx-auto bg-[var(--brand-surface)] border border-[var(--brand-border)] rounded-[6px] text-[14px] text-[var(--brand-fg)] font-[family-name:var(--brand-font-body)] shadow-[rgba(0,0,0,0.12)_0px_2px_4px_0px]",
    row: "border-b border-[var(--brand-border)] transition-colors duration-200 ease-in-out hover:bg-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    search:
      "flex-1 h-[40px] px-[12px] text-[14px] bg-[var(--brand-bg)] text-[var(--brand-fg)] border border-[var(--brand-border)] rounded-[6px] placeholder:text-[var(--brand-fg-muted)] transition-colors duration-200 ease-in-out hover:border-[var(--brand-hover)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--brand-primary)]",
    skeleton:
      "h-[16px] my-[8px] mx-[16px] rounded-[4px] bg-[var(--brand-neutral)]/20 animate-pulse motion-reduce:animate-none",
    table: "w-full border-collapse text-[14px]",
    toolbar: "flex items-center gap-[8px] p-[16px] border-b border-[var(--brand-border)]",
  },
};
