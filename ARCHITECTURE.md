# SHARETIME — Architecture

## Principes directeurs

1. **MVP d'abord** — parcours utilisateur fonctionnel avant les fonctionnalités secondaires
2. **Sécurité serveur** — toute opération sensible validée par PostgreSQL/Edge Functions
3. **Architecture comptable** — système ledger immuable, pas de champ de solde modifiable
4. **Privacy by design** — jamais d'adresse exacte, coordonnées approximatives uniquement

## Stack

### Mobile
- **React Native + Expo** (SDK 58)
- **Expo Router** — navigation basée sur les fichiers
- **TypeScript strict**
- **Zustand** — état global (auth, UI)
- **TanStack Query** — cache serveur, refetch automatique
- **React Hook Form + Zod** — formulaires validés

### Backend
- **Supabase** (PostgreSQL + Auth + Storage + Realtime)
- **PostGIS** — recherche géographique
- **Supabase Edge Functions** — logique métier sécurisée
- **Row Level Security** — toutes les tables

## Flux de données critiques

### Réservation et crédits

```
Utilisateur → demande réservation
  → Booking créé (status: pending)
  → Notification au prestataire

Prestataire → accepte
  → Edge Function / trigger PostgreSQL
  → Crédits réservés (balance_available → balance_reserved)
  → idempotency_key vérifié (anti double-dépense)
  → Booking: pending → accepted

Deux parties confirment completion
  → Trigger PostgreSQL atomique
  → Crédits transférés (debit requester, credit provider)
  → Ledger entry créé (double-entry accounting)
  → Stats profil mis à jour
```

### Sécurité des crédits

```
wallets.balance_available  → solde utilisable
wallets.balance_reserved   → bloqué en attente d'échange

wallet_transactions        → historique immuable (jamais modifié)
ledger_entries             → comptabilité double-entrée
credit_reservations        → suivi état des réservations

SECURITY DEFINER functions → seul moyen de modifier les wallets
Idempotency keys           → protection contre les doubles dépenses
```

## Schéma des permissions RLS

| Table | Lecture | Écriture |
|---|---|---|
| profiles | Public (non supprimés) | Propriétaire uniquement (role fixé à 'user') |
| listings | Published ou propriétaire | Propriétaire |
| bookings | Participants seulement | Requester (insert), participants (update) |
| wallets | Propriétaire | ❌ Triggers serveur uniquement |
| messages | Membres conversation | Membres conversation |
| reviews | Public | Reviewer (1 par réservation terminée) |
| audit_logs | ❌ | ❌ Service role uniquement |

## Modèle de transitions de réservation

```
pending
  ├─ accept (provider) → accepted
  │   └─ confirm (requester) → confirmed
  │       └─ start → in_progress
  │           └─ complete_provider → awaiting_confirmation
  │               └─ complete_requester → completed ✓ (transfert crédits)
  ├─ refuse (provider) → cancelled ↩ (remboursement si crédits réservés)
  └─ counter (provider) → counter_proposed
      ├─ accept (requester) → accepted
      └─ refuse (requester) → cancelled

[Depuis tout état sauf completed] dispute → disputed
[Depuis tout état confirmé] cancel → cancelled
```
