import React from 'react';

import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';

import NcrEmployeeDash from './components/EmployeeHome/NcrEmployeeDash';
import Login from './components/Login/Login';

const App = () => {
  return (
    <>
      <main>
        <Router>
          <Routes>
            <Route path="/" element={<Login />} />
            <Route path="/dashboard-ncr" element={<NcrEmployeeDash />} />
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
