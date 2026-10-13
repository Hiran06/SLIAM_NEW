import z from 'zod/v4';

import { ManualUpdateRequestZodValidation } from '../components/NCR/NCRAssetList/validations/ManualUpdateRequestZodValidation';

export type ManualUpdateRequest = z.infer<
  typeof ManualUpdateRequestZodValidation
>;
