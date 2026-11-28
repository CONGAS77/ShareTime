module.exports = {
  // Use ts-jest directly since jest-expo has compat issues with RN 0.88
  testEnvironment: 'node',
  transform: {
    '^.+\\.(ts|tsx)$': ['babel-jest', {
      configFile: false,
      presets: [
        ['@babel/preset-env', { targets: { node: 'current' } }],
        ['@babel/preset-typescript'],
      ],
      plugins: [],
    }],
  },
  testMatch: ['**/__tests__/**/*.test.ts', '**/__tests__/**/*.test.tsx'],
  moduleNameMapper: {
    '^@/(.*)$': '<rootDir>/src/$1',
    '^@components/(.*)$': '<rootDir>/src/components/$1',
    '^@services/(.*)$': '<rootDir>/src/services/$1',
    '^@stores/(.*)$': '<rootDir>/src/stores/$1',
    '^@utils/(.*)$': '<rootDir>/src/utils/$1',
    '^@constants/(.*)$': '<rootDir>/src/constants/$1',
    '^@types/(.*)$': '<rootDir>/src/types/$1',
    // Mock native modules
    '^react-native$': '<rootDir>/src/__mocks__/react-native.ts',
    '^@supabase/supabase-js$': '<rootDir>/src/__mocks__/supabase.ts',
    '^expo-constants$': '<rootDir>/src/__mocks__/expo-constants.ts',
    '^react-native-url-polyfill/auto$': '<rootDir>/src/__mocks__/empty.ts',
    '^@react-native-async-storage/async-storage$': '<rootDir>/src/__mocks__/async-storage.ts',
  },
  transformIgnorePatterns: ['node_modules/'],
};
