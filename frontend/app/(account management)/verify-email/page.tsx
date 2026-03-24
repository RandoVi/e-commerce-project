"use client"


import React, { useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import styles from "../../../styles/auth.module.css";
import { verifyEmailToken } from "../../services/registerService";

const VerifyEmailPage = () => {
  const router = useRouter();
  const searchParams = useSearchParams();
  const token = searchParams.get("token");
  const [status, setStatus] = useState<"loading" | "success" | "error">("loading");
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!token) {
      setStatus("error");
      setMessage("Missing verification token.");
      return;
    }
    const controller = new AbortController();
    verifyEmailToken(token, controller.signal)
      .then((data) => {
        if (data && !data.error) {
          setStatus("success");
          setMessage(data.message || "Email verified successfully!");
        } else {
          setStatus("error");
          setMessage(data.error || "Verification failed.");
        }
      })
      .catch(() => {
        setStatus("error");
        setMessage("Network error. Please try again.");
      });
    return () => controller.abort();
  }, [token]);

  const handleContinue = () => {
    router.push("/");
  };

  return (
    <div className={styles.authContainer}>
      <div className={styles.authBox}>
        <h1>Email Verification</h1>
        {status === "loading" && <p>Verifying your email...</p>}
        {status !== "loading" && <p>{message}</p>}
        {status === "success" && (
          <button className={styles.primaryBtn} onClick={handleContinue}>
            Continue to Shop
          </button>
        )}
        {status === "error" && (
          <button className={styles.primaryBtn} onClick={handleContinue}>
            Back to Home
          </button>
        )}
      </div>
    </div>
  );
};

export default VerifyEmailPage;
