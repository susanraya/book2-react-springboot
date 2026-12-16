# API Reference

> Maintained by QuorQ AI SDLC. Text between `sdlc:auto` markers is regenerated; anything outside them is yours and is kept.

<!-- sdlc:auto:start endpoints -->
| Method | Path | Handler | Source | Summary |
|---|---|---|---|---|
| POST | /auth/signin | postAuthSignin | `backend/src/main/java/app/api/ApiController.java:84` | Verify credentials and start a server-side session; generic message on mismatch. |
| POST | /auth/signout | postAuthSignout | `backend/src/main/java/app/api/ApiController.java:97` | Revoke the current session token on the server. |
| POST | /auth/signup | postAuthSignup | `backend/src/main/java/app/auth/AuthController.java:42` | Create an account with email and password (both required, email unique); hashes password and |
| DELETE | /books/{bookId} | deleteBooksByBookid | `backend/src/main/java/app/api/ApiController.java:244` | Delete an owned book. |
| PATCH | /books/{bookId} | patchBooksByBookid | `backend/src/main/java/app/api/ApiController.java:230` | Toggle an owned book's read status (title and author are immutable). |
| GET | /health | health | `backend/src/main/java/app/HealthController.java:11` | — |
| GET | /me | getMe | `backend/src/main/java/app/api/ApiController.java:112` | Return the current signed-in user; used by the SPA to gate private views. |
| GET | /shelves | getShelves | `backend/src/main/java/app/api/ApiController.java:120` | List the signed-in user's own shelves. |
| POST | /shelves | postShelves | `backend/src/main/java/app/api/ApiController.java:137` | Create a shelf (name required, max 100 chars, unique per user). |
| DELETE | /shelves/{shelfId} | deleteShelvesByShelfid | `backend/src/main/java/app/api/ApiController.java:176` | Delete an owned shelf and all its books. |
| PATCH | /shelves/{shelfId} | patchShelvesByShelfid | `backend/src/main/java/app/api/ApiController.java:160` | Rename an owned shelf under the same rules as creation. |
| GET | /shelves/{shelfId}/books | getShelvesByShelfidBooks | `backend/src/main/java/app/api/ApiController.java:191` | List books on an owned shelf newest-first with title, author, read status. |
| POST | /shelves/{shelfId}/books | postShelvesByShelfidBooks | `backend/src/main/java/app/api/ApiController.java:213` | Add a book (title and author required) to an owned shelf; blocked when full. |
<!-- sdlc:auto:end endpoints -->

<!-- sdlc:auto:start drift -->
_Code matches the designed API._
<!-- sdlc:auto:end drift -->

<!-- sdlc:auto:start source -->
Generated from commit `c2f68bb`
<!-- sdlc:auto:end source -->
