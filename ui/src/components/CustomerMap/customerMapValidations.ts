import z from 'zod/v4';

export const customerMapValidation = z.object({
  id: z.string().optional(),
  assetClass: z
    .string()
    .nonempty({ message: 'Asset class is required' })
    .min(1, { message: 'Asset class should atleast have 1 characters' })
    .max(4, {
      message: 'Asset class should not exceed 4 characters long',
    }),
  productId: z.union([
    z
      .string()
      .min(5, {
        message: 'Product ID should atleast be 5 characters long',
      })
      .max(15, {
        message: 'Product ID should not exceed 15 characters long',
      }),
    z.literal(''),
  ]),
  serviceId: z.object({
    serviceNbr: z
      .string()
      .nonempty({ message: 'Service ID is required' })
      .min(5, { message: 'Service ID should atleast be 5 characters long' })
      .max(15, {
        message: 'Service ID should not exceed 15 characters long',
      }),
  }),
  annualRate: z
    .string()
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
          'Annual Rate must be a non-empty, positive number without leading zeros or scientific notation',
      }
    )
    .transform((val) => Number(val)),
  coverage: z
    .string()
    .nonempty({ message: 'Coverage is required' })
    .min(1, {
      message: 'Coverage should atleast be 1 characters long',
    })
    .max(15, {
      message: 'Coverage should not exceed 15 characters long',
    }),
  customerNbr: z
    .string()
    .nonempty({ message: 'Customer Nbr is required' })
    .min(2, {
      message: 'Customer Nbr should atleast be 2 characters long',
    })
    .max(15, {
      message: 'Customer Nbr should not exceed 15 characters long',
    }),
  quoteNbr: z
    .string()
    .nonempty({ message: 'Quote Nbr is required' })
    .min(1, {
      message: 'Quote Nbr should atleast be 1 characters long',
    })
    .max(15, {
      message: 'Quote Nbr should not exceed 16 characters long',
    }),
});
