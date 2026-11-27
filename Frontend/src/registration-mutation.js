/** The caller supplies the service once the backend API contract is known. */
export function registrationMutationOptions(onRegister) {
  return {
    mutationKey: ['auth', 'register'],
    mutationFn: async payload => {
      if (typeof onRegister !== 'function') {
        throw new Error('Registration service is not configured.');
      }
      await onRegister(payload);
      // Do not retain a backend response that could contain credentials.
      return null;
    },
    retry: false,
    // Attempt immediately rather than queueing passwords until reconnection.
    networkMode: 'always',
    gcTime: 0,
  };
}
