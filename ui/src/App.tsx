import React from 'react';

import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import AssetMap from './components/AssetMap/AssetMap';
import Login from './components/Login/Login';

const App = () => {
  return (
    <>
      <main>
        <Router>
          <Routes>
            <Route path="/" element={<Login />} />
            <Route path="/dashboard-ncr" element={<AssetMap />} />
            <Route
              path="/dashboard"
              element={<div>Dashboard NCR Client</div>}
            />
          </Routes>
        </Router>
      </main>
    </>
  );
};

export default App;
