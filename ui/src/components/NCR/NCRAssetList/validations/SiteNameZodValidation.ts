import z from 'zod/v4';

export const SiteNameZodValidation = z.object({
  assetId: z.string().optional(),
  siteName: z.string().nonempty({ message: 'Site Name is required' }).max(170, {
    message: 'Site Name must be less than 170 characters',
  }),
});
