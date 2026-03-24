import { useState } from "react";
import styles from "./PasswordRequirementsDropdown.module.css"
export default function PasswordRequirementsDropdown() {
    const [show, setShow] = useState(false);
    return (
        <div className={styles.container}>
            <button
                type="button"
                aria-expanded={show}
                aria-controls="password-req-list"
                onClick={() => setShow((v) => !v)}
                className={styles.toggleBtn}
            >
                {show ? 'Hide Password Requirements' : 'Show Password Requirements'}
            </button>
            {show && (
                <div
                    id="password-req-list"
                    className={styles.dropdown}
                >
                    <ul className={styles.list}>
                        <li>At least 8 characters</li>
                        <li>At least one uppercase letter (A-Z)</li>
                        <li>At least one lowercase letter (a-z)</li>
                        <li>At least one number (0-9)</li>
                        <li>At least one special character (!@#$%^&*)</li>
                    </ul>
                </div>
            )}
        </div>
    );
}