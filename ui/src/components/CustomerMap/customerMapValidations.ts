import z from 'zod/v4';

export const customerMapValidation = z.object({
  id: z.string().optional(),
  assetClass: z
    .string()
    .nonempty({ message: 'Asset class should have at least one character.' })
    // .min(1, { message: 'Asset class should have at least one character' })
    .max(4, {
      message: 'Asset class should not exceed 4 characters.',
    }),
  productId: z.union([
    z
      .string()
      .min(5, {
        message: 'Product ID should have at least 5 characters.',
      })
      .max(15, {
        message: 'Product ID should not exceed 15 characters.',
      }),
    // z.literal(''),
  ]),
  serviceId: z.object({
    serviceNbr: z
      .string()
      .nonempty({ message: 'Service ID should have at least 5 characters.' })
      // .min(5, { message: 'Service ID should have at least 5 characters' })
      .max(15, {
        message: 'Service ID should not exceed 15 characters.',
      }),
  }),
  annualRate: z
    .string()
    /* .nonempty({ message: 'Annual Rate should be zero or greater.' }) */
    .refine(
      (val) => {
        // Check if not empty and is a valid positive number format
        return (
          val.trim() !== '' &&
          !/[eE]/.test(val) &&
          !/^-/.test(val) &&
          (val === '0' || !/^0\d/.test(val)) &&
          /^(0|[1-9]\d*)(\.\d+)?$/.test(val)
        );
      },
      {
        message:
          'Annual Rate must be a non-empty, positive number without leading zeros or scientific notation.',
      }
    )
    .transform((val) => Number(val)),
  coverage: z
    .string()
    .nonempty({ message: 'Coverage Code should have at least one character.' })
    /* .min(1, {
      message: 'Coverage Code should have at least one character.',
    }) */
    .max(15, {
      message: 'Coverage Code should not exceed 15 characters.',
    }),
  customerNbr: z
    .string()
    .nonempty({ message: 'Customer Nbr should have at least 2 characters.' })
    /* .min(2, {
      message: 'Customer Nbr should have at least 2 characters',
    }) */
    .max(15, {
      message: 'Customer Nbr should not exceed 15 characters.',
    }),
  quoteNbr: z
    .string()
    .nonempty({ message: 'Quote Nbr should have at least one character.' })
    /* .min(1, {
      message: 'Quote Nbr should have at least one character',
    }) */
    .max(15, {
      message: 'Quote Nbr should not exceed 16 characters.',
    }),
});
