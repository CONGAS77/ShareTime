# SHARETIME

> *Your Time. Your Value.*

Application mobile de partage de compétences et d'échanges de services basée sur une économie de temps : **1 crédit = 1 minute**.

---

## Démarrage rapide

### Prérequis

- Node.js ≥ 18
- Expo CLI : `npm install -g expo-cli`
- Un projet Supabase configuré

### Installation

```bash
cd sharetime
npm install
cp .env.example .env
# Remplissez vos valeurs Supabase dans .env
npx expo start
```

### Variables d'environnement

```env
EXPO_PUBLIC_SUPABASE_URL=https://your-project.supabase.co
EXPO_PUBLIC_SUPABASE_ANON_KEY=your-anon-key
```

---

## Configuration Supabase

### 1. Créer le projet Supabase

1. Allez sur [supabase.com](https://supabase.com)
2. Créez un nouveau projet
3. Récupérez l'URL et la clé `anon` depuis Settings → API

### 2. Appliquer les migrations

```bash
# Via l'interface SQL de Supabase ou la CLI
supabase db push

# Ou manuellement dans l'ordre :
# supabase/migrations/001_initial_schema.sql
# supabase/migrations/002_triggers_functions.sql
# supabase/migrations/003_rls_policies.sql
# supabase/migrations/004_seed_dev.sql  ← dev seulement
```

### 3. Déployer les Edge Functions

```bash
supabase functions deploy booking-transition
```

---

## Structure du projet

```
sharetime/
├── app/                      # Expo Router — écrans
│   ├── _layout.tsx           # Root layout + providers
│   ├── index.tsx             # Guard auth
│   ├── onboarding.tsx        # Création de profil
│   ├── (auth)/               # Connexion, inscription
│   ├── (tabs)/               # Navigation principale
│   │   ├── index.tsx         # Accueil
│   │   ├── explore.tsx       # Recherche
│   │   ├── publish.tsx       # Publier une annonce
│   │   ├── exchanges.tsx     # Mes échanges
│   │   └── profile.tsx       # Mon profil
│   ├── listing/[id].tsx      # Détail annonce
│   ├── booking/              # Réservations
│   └── conversation/[id].tsx # Messagerie
│
├── src/
│   ├── components/           # Composants réutilisables
│   │   ├── ui/               # Design system (Button, Input, Card…)
│   │   ├── listings/         # ListingCard
│   │   ├── profile/          # ProfileCard
│   │   ├── wallet/           # WalletCard
│   │   └── messaging/        # ChatComponents
│   ├── constants/            # Thème, catégories
│   ├── lib/                  # Client Supabase
│   ├── services/             # API services
│   ├── stores/               # Zustand stores
│   ├── types/                # Types TypeScript
│   ├── utils/                # Utilitaires + validators
│   └── __tests__/            # Tests critiques
│
└── supabase/
    ├── migrations/           # SQL versionnés
    └── functions/            # Edge Functions
```

---

## Tests

```bash
npm test
```

Les tests couvrent :
- Vérification d'âge (≥ 18 ans)
- Transitions de statut de réservation
- Formatage des crédits
- Sécurité du portefeuille

---

## Fonctionnalités MVP

| Fonctionnalité | Statut |
|---|---|
| Inscription / Connexion | ✅ |
| Restriction 18+ côté client | ✅ |
| Onboarding profil & compétences | ✅ |
| Publication d'annonces (offre/demande) | ✅ |
| Recherche et filtres | ✅ |
| Détail d'annonce | ✅ |
| Demande de réservation | ✅ |
| Transitions de réservation (serveur) | ✅ |
| Portefeuille avec ledger | ✅ |
| Réservation atomique de crédits | ✅ |
| Transfert de crédits à la completion | ✅ |
| Remboursement sur annulation | ✅ |
| Messagerie temps réel | ✅ |
| Avis post-échange | ✅ (schema) |
| Notifications | ✅ (schema + push) |
| Signalement | ✅ (schema) |
| Blocage | ✅ (schema) |
| RLS sur toutes les tables | ✅ |
| Données de démonstration (dev) | ✅ |

---

## Sécurité

- **RLS** activée sur toutes les tables Supabase
- **Transitions de statut** validées uniquement côté serveur (Edge Functions)
- **Crédits** jamais modifiables par le client — PostgreSQL SECURITY DEFINER
- **Double dépense** protégée par `idempotency_key` unique
- **Vérification d'âge** effectuée côté client + stockée dans les métadonnées auth
- **Localisation** : jamais de coordonnées exactes exposées (arrondi à ~1km)
- **Service role** jamais dans le code mobile
- **Rôles admin** uniquement modifiables via la console Supabase

## ⚠️ À faire avant la production

- [ ] Vérifier l'âge côté serveur via Edge Function
- [ ] Configurer les auth providers (Apple, Google)
- [ ] Configurer Expo Notifications avec vos credentials
- [ ] Revue juridique RGPD
- [ ] Configuration EAS Build pour le déploiement
- [ ] Mettre en place les rate limiters sur les routes sensibles
- [ ] Supprimer les données de seed (migration 004) en production
