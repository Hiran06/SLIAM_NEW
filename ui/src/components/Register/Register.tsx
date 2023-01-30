import React, { useState } from 'react';

import './Register.scss';
import { Button } from 'antd';

import RegisterNCR from '../RegistrationForms/RegisterNCR';
import RegisterNCRClient from '../RegistrationForms/RegisterNCRClient';

interface Props {
  parentToChild: (value: boolean) => void;
}

const Register: React.FC<Props> = ({ parentToChild }) => {
  const [registerNCR, setRegisterNCR] = useState(false);
  const [registerNCRClient, setRegisterNCRClient] = useState(false);

  const showForm = (formName: string) => {
    if (formName === 'ncr') {
      setRegisterNCR(true);
      setRegisterNCRClient(false);
    } else if (formName === 'ncrClient') {
      setRegisterNCRClient(true);
      setRegisterNCR(false);
    }
  };
  return (
    <>
      <div className="register-forms">
        <p className="text-2xl font-bold mb-4 text-center">
          Select Account Type
        </p>
        <div className="options">
          <Button
            type="primary"
            className={` tab-button ${registerNCR ? 'active' : ''}`}
            onClick={() => showForm('ncr')}
          >
            Create NCR Account
          </Button>
          <Button
            type="primary"
            className={` tab-button ${registerNCRClient ? 'active' : ''}`}
            onClick={() => showForm('ncrClient')}
          >
            Create NCR Client Account
          </Button>
        </div>

        {registerNCR && <RegisterNCR backToLogin={parentToChild} />}
        {registerNCRClient && <RegisterNCRClient backToLogin={parentToChild} />}
      </div>
    </>
  );
};

export default Register;
