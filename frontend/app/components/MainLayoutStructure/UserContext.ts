import { createContext } from "react";
import type { SessionVerificationDTO } from '../../services/sessionService';

export const UserContext = createContext<SessionVerificationDTO | null>(null);
