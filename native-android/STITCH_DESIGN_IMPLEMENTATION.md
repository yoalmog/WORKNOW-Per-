# WORKNOW Perú — Stitch design implementation

The Stitch mobile concepts are implemented in the existing Native Android app (Kotlin + Jetpack Compose), not as embedded HTML pages.

## Shared visual system
- Peruvian teal primary palette, cool light surfaces, dark mode, rating gold and semantic success colors.
- Shared Material 3 typography scale, 16/12/24dp corner system, 16dp page gutters and 20–24dp section rhythm.
- Shared theme tokens are applied across all Compose destinations so forms, cards, tabs, navigation and dialogs use one visual language.

## Screen mapping
- Inicio: native home dashboard, quick actions, popular categories and live featured professionals from Supabase.
- Buscar Profesionales: native search, map/list switch, provider cards, sorting and public service-area map.
- Perfil Profesional: provider identity, portfolio, aggregate rating, verified reviews and eligible completed-job review submission.
- Publicar Trabajo: native category, description, location and budget form; payment method remains CASH only.
- Calificar Servicio: verified booking review flow is presented in the provider profile review section; one eligible completed booking per review, star rating, written feedback and optional photo.
- Panel de Administración: live Supabase queues for applications, providers, documents and disputes, plus operational summary and search.
- Configuración: language selector (Peruvian Spanish, English, Hebrew), dark mode, account links and sign-out. Hebrew selection applies RTL layout direction app-wide.

## Product constraints
- Native Android remains the delivery target.
- Supabase remains the source of authenticated and operational data.
- Payment method remains cash only.
- No change to database schema is included in this design pass.
