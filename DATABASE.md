# SHARETIME — Base de données PostgreSQL & PostGIS

## Vue d'ensemble

Le schéma PostgreSQL est versionné dans `supabase/migrations/` :
1. `001_initial_schema.sql` — Tables, index, contraintes, types enum, PostGIS
2. `002_triggers_functions.sql` — Triggers atomiques, gestion des crédits, calculs de notes
3. `003_rls_policies.sql` — Politiques Row Level Security (RLS) sur toutes les tables
4. `004_seed_dev.sql` — Données de démonstration (environnement dev uniquement)

---

## Tables principales

### Utilisateurs & Profils
- **`profiles`** : profils publics (`display_name`, `avatar_url`, `bio`, `city`, `role`, `avg_rating`, `total_reviews`, `exchanges_given`, `exchanges_received`, `hours_given`, `hours_received`, suppression logique `is_deleted`).
- **`user_preferences`** : préférences de notification et de recherche privées.
- **`user_skills`** : compétences proposées (`offered`) et recherchées (`wanted`).

### Annonces & Catégories
- **`categories`** : 11 catégories initiales pré-peuplées.
- **`listings`** : offres et demandes (`type`, `duration_minutes`, `modality`, `status`, `location_label`, `location_point GEOGRAPHY(POINT, 4326)`). Index GIST PostGIS sur `location_point`.
- **`listing_images`** : photos facultatives associées aux annonces.
- **`favorites`** : annonces mises en favoris (`UNIQUE(user_id, listing_id)`).
- **`availability_slots`** : créneaux disponibles / bloqués.

### Réservations & Banque de temps (Ledger)
- **`bookings`** : réservations avec statuts validés côté serveur (`pending`, `accepted`, `counter_proposed`, `confirmed`, `in_progress`, `awaiting_confirmation`, `completed`, `cancelled`, `disputed`, `expired`). Contrainte `CHECK (requester_id <> provider_id)`.
- **`booking_events`** : journal immuable des transitions d'état.
- **`wallets`** : soldes `balance_available` et `balance_reserved` (`CHECK >= 0`). 60 crédits offerts à l'inscription via trigger.
- **`wallet_transactions`** : journal immuable protégé par `idempotency_key` unique (anti double-dépense).
- **`ledger_entries`** : écritures comptables en partie double (`debit_wallet`, `credit_wallet`, `amount`).
- **`credit_reservations`** : suivi des crédits immobilisés pendant un échange.

### Messagerie, Avis & Modération
- **`conversations`**, **`conversation_members`**, **`messages`** : messagerie privée restreinte aux participants.
- **`reviews`** : notes 1-5, ponctualité, qualité (`UNIQUE(booking_id, reviewer_id)`).
- **`notifications`** : notifications internes et push.
- **`reports`**, **`blocks`** : signalements et blocages.
- **`communities`**, **`community_members`** : fondations communautaires locales/thématiques.
- **`audit_logs`** : journalisation des actions sensibles (accès `service_role` uniquement).

---

## Garanties transactionnelles

- **Réservation de crédits** : déclenchée atomiquement par `reserve_credits_on_booking_accept()` lors du passage à `accepted` avec vérification du solde et clé d'idempotence `reserve:<booking_id>`.
- **Transfert à la complétion** : déclenché par `transfer_credits_on_completion()` lors du passage à `completed`, générant débit, crédit et écriture double `ledger_entries`.
- **Remboursement** : déclenché par `refund_on_cancellation()` lors d'une annulation si des crédits sont encore `reserved`.
