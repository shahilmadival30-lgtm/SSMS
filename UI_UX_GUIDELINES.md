# UI/UX Design Guidelines

## Brand Identity
- **Name:** Smart Student Management System (`SSMS` — *Smart Campus Suite*)
- **Mark:** Geometric institutional mortarboard SVG mark in deep navy (`#1E3A5F`) with restrained teal (`#5EEAD4` / `#0F766E`) accent.

## Color System
| Token | Light Mode | Dark Mode | Usage |
|---|---|---|---|
| Primary | `#1E3A5F` (`navy-800`) | `#243B6B` / `#5D83B8` | Primary CTAs, active nav, table headers |
| Secondary | `#3B6EA5` (`navy-500`) | `#5D83B8` | Links, secondary emphasis |
| Accent | `#0F766E` (`tealaccent-700`) | `#5EEAD4` / `#0D9488` | Highlights, focus rings, positive accent |
| Canvas | `#F6F7F9` | `#0B1120` | Page background |
| Surface Card | `#FFFFFF` | `#0F172A` (`slate-900`) | Cards, modals, dropdowns |
| Border | `#E2E8F0` | `#1E293B` | Subtle structural dividers |
| Status | Green / Amber / Red / Blue | Accessible tinted dark badges | Attendance, grades, payments, priorities |

## Typography
- **Font:** `Inter` (Google Fonts) with system sans fallback.
- **Numbers:** `tabular-nums` applied to KPIs, marks, SGPA/CGPA, attendance percentages, receipt amounts, and pagination.
- **Hierarchy:** Bold tracked page titles (`2xl`), concise uppercase tracking labels (`xs`), comfortable `14px` body density for enterprise data tables.

## Reusable Components (`src/components/ui/index.tsx`)
`BrandLogo`, `Button`, `Card`, `StatCard`, `Badge`, `PageHeader`, `SearchInput`, `Modal`, `ConfirmDialog`, `Tabs`, `SkeletonRows`, `EmptyState`, `ErrorState`, `Pagination`.

## Responsive & Theme Support
- Fully responsive from `360px` mobile drawers to `1440px+` wide dashboards.
- Persistent `light` / `dark` / `system` theme stored in `localStorage` (`ssms_theme`).
