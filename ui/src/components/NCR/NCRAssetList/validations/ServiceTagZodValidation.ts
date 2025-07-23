import z from 'zod/v4';

export const ServiceTagZodValidation = z.object({
  assetId: z.string().optional(),
  serviceTag: z.string().max(30, {
    message: 'Service Tag should not exceed 30 characters long',
  }),
});
