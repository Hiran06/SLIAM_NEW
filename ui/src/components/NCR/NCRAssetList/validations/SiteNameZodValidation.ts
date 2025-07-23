import z from 'zod/v4';

export const ServiceTagZodValidation = z.object({
  assetId: z.string().optional(),
  siteName: z.string().nonempty({ message: 'Site Name is required' }),
});
