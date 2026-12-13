# Changes needed in the auth service

The auth service (Machine Token Service) owns all roles. Today it only knows `USER` and `ADMIN`, and nothing can change a role. The data service needs two additions:

1. the role `SUPER_ADMIN`
2. an endpoint with which the super admin changes the role of another user

Everything else keeps working without this change. Only approving an *admin access* request fails, with `502 AUTH_SERVICE_ERROR`; the request then stays open and can be approved later.

## Apply the patch

The complete change, including a test, is in [auth-service-role-change.patch](auth-service-role-change.patch). It was tested against commit `918f1b3` of `machine_token_service`: all 18 tests pass.

```bash
cd machine_token_service
git apply ../anobyt_dataService/docs/auth-service-role-change.patch
./mvnw test
```

| File | Change |
|---|---|
| `entity/Role.java` | `USER, ADMIN, SUPER_ADMIN` |
| `dto/ChangeRoleRequest.java` | new: `{"role": "ADMIN"}` |
| `controller/AdminUserController.java` | new: `PUT /api/v1/admin/users/{id}/role` |
| `service/UserService.java` | new method `changeRole` |
| `ChangeRoleTest.java` | new test |

## The endpoint

```
PUT https://auth.anobyt.in/api/v1/admin/users/{userId}/role
Authorization: Bearer <access token of the super admin>

{"role": "ADMIN"}      or {"role": "USER"} to take the right away again
```

| Result | When |
|---|---|
| 200 + profile | Role changed, or it already was this role |
| 401 | No valid token |
| 403 `FORBIDDEN` | The caller is not the super admin. Checked in the database, not only in the token |
| 403 `ROLE_NOT_ASSIGNABLE` | Somebody tried to assign `SUPER_ADMIN`. That is only possible in the database |
| 403 `SUPER_ADMIN_PROTECTED` | The target is a super admin |
| 404 `USER_NOT_FOUND` | Unknown user |

The data service calls it with the super admin's own token. No shared secret between the services is needed.

## Set the super admin: the order matters

1. **First deploy the patched auth service.** The current version does not know `SUPER_ADMIN`. If the value is already in the database, that account can no longer sign in.
2. Sign up normally with the account.
3. Set the role in the auth database (`anobyt_token_service`):
   ```js
   db.users.updateOne({ email: "<your e-mail, lower case>" }, { $set: { role: "SUPER_ADMIN" } })
   ```
4. Sign in again. The token now contains `"roles": ["SUPER_ADMIN"]`.

## How a user becomes an administrator

1. The user buys a plan; the payment is verified.
2. The user sends a request of type `ADMIN_ACCESS` (*Your requests* in the dashboard).
3. The super admin approves it: `POST /api/v1/admin/requests/{id}/approve`.
4. The data service calls the endpoint above. Only if that succeeds does the request become `APPROVED`.
5. The user's next token refresh contains the role `ADMIN`. The frontend should refresh the token when it sees the approval.

A payment alone never makes anyone an administrator. An `ADMIN` manages the students of their own batches (including refunds of these students) and can change prices and website content, so the decision stays with the super admin.

When an administrator is demoted, tokens that were already issued stay valid for up to 15 minutes.
