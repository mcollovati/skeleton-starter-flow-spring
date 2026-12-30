import { configureAuth } from '@vaadin/hilla-react-auth';
import { HelloService } from 'Frontend/generated/endpoints';

// React views with loginRequired stay empty without this
const auth = configureAuth(HelloService.currentUser);

export const useAuth = auth.useAuth;
export const AuthProvider = auth.AuthProvider;
