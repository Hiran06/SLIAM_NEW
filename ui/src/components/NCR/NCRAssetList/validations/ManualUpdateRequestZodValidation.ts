import z from 'zod/v4';

export const ManualUpdateRequestZodValidation = z
  .object({
    assetId: z.string().trim().min(1, {
      message: 'An asset ID is required to submit a manual update request.',
    }),
    requesterNote: z
      .string()
      .trim()
      .min(1, { message: 'A requester note is required.' })
      .min(5, {
        message: 'Requester note must be between 5 and 500 characters.',
      })
      .max(500, {
        message: 'Requester note must be between 5 and 500 characters.',
      }),
    actionType: z.enum(['ADD', 'ADD_AND_MOVE', 'CANCEL', 'MOVE']),
    newSiteNbr: z.string().trim().optional(),
  })
  .refine(
    (data) =>
      (data.actionType !== 'MOVE' && data.actionType !== 'ADD_AND_MOVE') ||
      Boolean(data.newSiteNbr),
    {
      message: 'A destination site is required to move an asset.',
      path: ['newSiteNbr'],
    }
  );
