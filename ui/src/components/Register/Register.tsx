import React, { useState } from 'react';

import './Register.scss';
import { Button } from 'antd';

import UserServices from '../../APIServices/UserServices';
import Confirmation from '../Confirmation/Confirmation';
import RegisterNCR from '../RegistrationForms/RegisterNCR';
import RegisterNCRClient from '../RegistrationForms/RegisterNCRClient';

interface Props {
  backToLogin: (value: boolean) => void;
}

const Register: React.FC<Props> = ({ backToLogin }) => {
  const [registerNCR, setRegisterNCR] = useState<boolean>(false);
  const [registerNCRClient, setRegisterNCRClient] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(false);
  const [showConfirmation, setShowConfirmation] = useState<boolean>(false);
  const [user, setUser] = useState<any>({});

  const handleSubmit = async (value: any) => {
    setLoading(true);
    console.log(value, user);
    try {
      const response = await UserServices.createNewUser(user);
      setLoading(false);
      return response;
    } catch (error) {
      console.log(error);
      setLoading(false);
    }
  };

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
        {!showConfirmation ? (
          <>
            <div className="slide-fwd-center">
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
            </div>

            {registerNCR && (
              <RegisterNCR
                backToLogin={backToLogin}
                handleSubmit={handleSubmit}
                loading={loading}
                setUser={setUser}
              />
            )}
            {/* {registerNCRClient && (
              <RegisterNCRClient
                backToLogin={backToLogin}
                handleSubmit={handleSubmit}
                loading={loading}
              />
            )} */}
          </>
        ) : (
          <div className="confirmation-container">
            <Confirmation
              title="Welcome to SLiAM"
              message="Thank you for requesting an account. You will receive an email once your account has been approved and you will be able to log into the system."
            />
            <Button
              type="primary"
              onClick={() => backToLogin(false)}
              size="large"
              loading={loading}
            >
              Back to Login
            </Button>
          </div>
        )}
      </div>
    </>
  );
};

export default Register;
