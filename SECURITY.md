# SHARETIME — Sécurité et protection des données

## Modèle de sécurité

SHARETIME applique le principe du moindre privilège à chaque couche :

1. **Client mobile** : utilise uniquement la clé `EXPO_PUBLIC_SUPABASE_ANON_KEY`. La clé `service_role` n'est jamais incluse dans le code client.
2. **Row Level Security (RLS)** : activée sur **100 % des tables** dans `003_rls_policies.sql`.
3. **Logique serveur** : les transitions de statut de réservation et les mouvements de crédits sont exécutés exclusivement côté serveur (`booking-transition` Edge Function + triggers `SECURITY DEFINER`).

---

## Règles critiques appliquées

### 1. Portefeuille & Crédits
- Aucune politique `INSERT`, `UPDATE` ou `DELETE` client sur `wallets`, `wallet_transactions`, `ledger_entries` ou `credit_reservations`.
- Un utilisateur ne peut lire que son propre portefeuille (`user_id = auth.uid()`).
- Les doubles dépenses sont bloquées par `idempotency_key UNIQUE` et contraintes `CHECK (balance_available >= 0)` / `CHECK (balance_reserved >= 0)`.

### 2. Rôles et Administration
- La politique `profiles_update_own` impose `WITH CHECK (user_id = auth.uid() AND role = 'user')` : aucun utilisateur ne peut s'auto-promouvoir `moderator` ou `admin`.
- `audit_logs` a une politique `USING (FALSE)` : accessible uniquement via `service_role`.

### 3. Messagerie & Réservations
- Seuls `requester_id` et `provider_id` peuvent consulter ou modifier leurs réservations.
- Seuls les membres listés dans `conversation_members` peuvent lire ou envoyer des messages dans une conversation.

### 4. Restriction d'âge (18+) & Vie privée
- Inscription vérifiée pour les personnes majeures (`isAdult` >= 18 ans).
- Géolocalisation strictement approximative (`sanitizeLocationForDisplay` arrondit à ~1 km ; aucune adresse exacte stockée ni exposée).
- Suppression logique du profil (`is_deleted`) disponible dans les paramètres conformément au RGPD.

---

## Actions requises avant mise en production

- Vérification d'âge et captcha/anti-abus côté serveur (Edge Function / Supabase Auth Hook).
- Limitation de débit (rate limiting) sur les endpoints sensibles (auth, booking, reports).
- Revue juridique et mise en conformité RGPD (CGU, politique de confidentialité, DPO).
- Désactivation / non-application de `004_seed_dev.sql` en environnement de production.
