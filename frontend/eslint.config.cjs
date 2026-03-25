// Use Next.js ESLint shareable flat config directly
const nextConfig = require('eslint-config-next');

// Add project-specific rule relaxations and overrides to reduce blocking errors
// Global relaxations (applies to source files)
nextConfig.push({
	files: ['**/*.{js,jsx,ts,tsx}'],
	rules: {
		'react/no-unescaped-entities': 'off',
		'react-hooks/set-state-in-effect': 'off',
		'react-hooks/immutability': 'off'
	}
});

// Test-specific relaxations
nextConfig.push({
	files: ['**/__tests__/**', '**/*.test.*'],
	rules: {
		'react/display-name': 'off',
		'@next/next/no-img-element': 'off'
	}
});

module.exports = nextConfig;
