# Super-admin Temporary Password

When the application initializes a `SUPER_ADMIN` account on first startup, a temporary password is generated and written to a local file.

- Default path (non-Docker): `superadmin_temp.txt` in the backend application's working directory.
- Docker Compose path (default in this repo): `/app/uploads/superadmin_temp.txt` inside the backend container, bound to `backend/uploads/superadmin_temp.txt` on the host.
- You can override the file path with `APP_ADMIN_TEMP_FILE_PATH`.

- The file is written with restrictive POSIX permissions (`rw-------`) where the filesystem supports them.
- After you retrieve the temporary password, delete the file immediately: `rm superadmin_temp.txt`.
- If the application cannot write the file, it will emit a warning to the application logs; the password itself is not printed to stdout.
- If a `SUPER_ADMIN` still requires initial setup and the file is missing at startup, the backend regenerates a new temporary password and recreates the file.

For production deployments, avoid relying on local files for secrets—use a secrets manager (Vault, AWS Secrets Manager, Azure Key Vault) or a secure operator workflow instead.

If you want me to also add a single-line pointer to the root `README.md` referencing this document, I attempted to patch it but the edit failed; I can retry or you can permit me to overwrite the README with the updated content.
