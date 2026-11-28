# SHARETIME — Guide de tests et validation

## Exécution des tests

```bash
# Tests unitaires et règles métier critiques
npm test

# Vérification TypeScript stricte
npm run lint
```

---

## Périmètre couvert (`src/__tests__/critical.test.ts`)

1. **Vérification d'âge (18+)** :
   - Accepte les utilisateurs de 18 ans et plus.
   - Refuse les mineurs (17 ans, < 1 an).
2. **Moteur de transition des réservations** :
   - Valide les transitions autorisées selon l'acteur (`provider` vs `requester`).
   - Bloque les transitions illégales (ex : un demandeur qui tente d'accepter sa propre demande, ou modification d'un échange `completed`).
3. **Sécurité du portefeuille** :
   - Validation des montants strictement positifs.
   - Formatage cohérent 1 crédit = 1 minute.
4. **Smart Matching & Confidentialité géographique** :
   - Scoring explicable basé sur compétences, catégorie, modalité, ville et fiabilité.
   - Arrondi des coordonnées géographiques (~1 km) pour ne jamais exposer d'adresse exacte.

---

## Vérification des migrations SQL et permissions RLS

Avec Supabase CLI installée localement :

```bash
supabase db reset
supabase test db
```

Scénarios de sécurité à valider sur l'instance Supabase cible :
- Un utilisateur authentifié ne peut pas mettre à jour `wallets.balance_available`.
- Un utilisateur authentifié ne peut pas modifier `profiles.role` vers `admin`.
- Un utilisateur tiers ne peut pas lire les `bookings` ni les `messages` d'une autre paire d'utilisateurs.
- L'idempotence empêche un double débit/crédit pour un même `booking_id`.
