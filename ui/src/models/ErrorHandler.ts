export type ErrorHandler = {
  response: {
    status: number;
    data: {
      error: {
        message: string;
      };
    };
  };
};
