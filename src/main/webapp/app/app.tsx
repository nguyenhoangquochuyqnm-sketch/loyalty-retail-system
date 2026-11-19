import 'react-toastify/dist/ReactToastify.css';
import './app.scss';
import 'app/config/dayjs';

import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BrowserRouter } from 'react-router';

import { ToastContainer } from 'react-toastify';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import AppRoutes from 'app/routes';
import { hasAnyAuthority } from 'app/shared/auth/private-route';
import ErrorBoundary from 'app/shared/error/error-boundary';
import { Authority } from 'app/shared/jhipster/constants';
import Footer from 'app/shared/layout/footer/footer';
import Header from 'app/shared/layout/header/header';
import ControlPanelSidebar from 'app/shared/layout/sidebar/control-panel-sidebar';
import { getProfile } from 'app/shared/reducers/application-profile';
import { getSession } from 'app/shared/reducers/authentication';

const baseHref = document.querySelector('base')!.getAttribute('href')!.replace(/\/$/, '');

export const App = () => {
  const dispatch = useAppDispatch();
  const [controlPanelOpen, setControlPanelOpen] = useState(false);
  const controlPanelToggleRef = useRef<HTMLButtonElement>(null);
  const viewContainerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    dispatch(getSession());
    dispatch(getProfile());
  }, []);

  const currentLocale = useAppSelector(state => state.locale.currentLocale);
  const isAuthenticated = useAppSelector(state => state.authentication.isAuthenticated);
  const account = useAppSelector(state => state.authentication.account);
  const isAdmin = useAppSelector(state => hasAnyAuthority(state.authentication.account.authorities, [Authority.ADMIN]));
  const ribbonEnv = useAppSelector(state => state.applicationProfile.ribbonEnv);
  const isInProduction = useAppSelector(state => state.applicationProfile.inProduction);
  const isOpenAPIEnabled = useAppSelector(state => state.applicationProfile.isOpenAPIEnabled);

  const showControlPanel = isAuthenticated && isAdmin;
  const closeControlPanel = useCallback(() => setControlPanelOpen(false), []);

  useEffect(() => {
    if (!showControlPanel) {
      setControlPanelOpen(false);
    }
  }, [showControlPanel]);

  useEffect(() => {
    const viewEl = viewContainerRef.current;
    if (!viewEl) {
      return;
    }
    viewEl.inert = showControlPanel && controlPanelOpen;
  }, [showControlPanel, controlPanelOpen]);

  const paddingTop = '3.75rem';
  return (
    <BrowserRouter basename={baseHref}>
      <div className="app-container" style={{ paddingTop }}>
        <ToastContainer position="top-left" className="toastify-container" toastClassName="toastify-toast" />
        <ErrorBoundary>
          <Header
            isAuthenticated={isAuthenticated}
            isAdmin={isAdmin}
            authorities={account.authorities}
            userEmail={account.email}
            role={account.role}
            currentLocale={currentLocale}
            ribbonEnv={ribbonEnv}
            isInProduction={isInProduction}
            isOpenAPIEnabled={isOpenAPIEnabled}
            hasSidebar={showControlPanel}
            sidebarOpen={controlPanelOpen}
            onToggleSidebar={() => setControlPanelOpen(prev => !prev)}
            sidebarToggleRef={controlPanelToggleRef}
          />
        </ErrorBoundary>
        <div className={`app-shell ${showControlPanel ? 'app-shell--with-sidebar' : ''}`.trim()}>
          {showControlPanel && (
            <ControlPanelSidebar
              open={controlPanelOpen}
              showOpenAPI={isOpenAPIEnabled}
              onClose={closeControlPanel}
              toggleButtonRef={controlPanelToggleRef}
            />
          )}
          <div ref={viewContainerRef} className="view-container" id="app-view-container">
            <main className="app-main-container">
              <ErrorBoundary>
                <AppRoutes />
              </ErrorBoundary>
            </main>
            <Footer />
          </div>
        </div>
      </div>
    </BrowserRouter>
  );
};

export default App;
